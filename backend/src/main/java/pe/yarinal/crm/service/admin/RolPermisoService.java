package pe.yarinal.crm.service.admin;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.request.ActualizarPermisosRolRequest;
import pe.yarinal.crm.dto.admin.response.PermisoResponse;
import pe.yarinal.crm.dto.admin.response.RolResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.PermisoRepository;
import pe.yarinal.crm.repository.admin.RolRepository;
import pe.yarinal.crm.service.common.AuditoriaService;

@Service
public class RolPermisoService {

    private static final Set<String> PERMISOS_MINIMOS_ADMIN = Set.of(
            "ADMIN:LEER", "ADMIN:CREAR", "ADMIN:EDITAR", "ADMIN:ELIMINAR", "AUDITORIA:LEER"
    );

    private final RolRepository rolRepository;
    private final PermisoRepository permisoRepository;
    private final AdminMapper adminMapper;
    private final AuditoriaService auditoriaService;

    public RolPermisoService(
            RolRepository rolRepository,
            PermisoRepository permisoRepository,
            AdminMapper adminMapper,
            AuditoriaService auditoriaService
    ) {
        this.rolRepository = rolRepository;
        this.permisoRepository = permisoRepository;
        this.adminMapper = adminMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<PermisoResponse> listarPermisos() {
        return permisoRepository.findAllByOrderByModuloAscAccionAsc().stream()
                .map(adminMapper::toPermisoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RolResponse> listarRoles() {
        return rolRepository.findAllByOrderByIdAsc().stream()
                .map(adminMapper::toRolResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RolResponse obtenerRol(Long id) {
        Rol rol = rolRepository.findConPermisosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el rol con id " + id + "."));
        return adminMapper.toRolResponse(rol);
    }

    @Transactional
    public RolResponse actualizarPermisos(Long id, ActualizarPermisosRolRequest request, String ipHash) {
        Rol rol = rolRepository.findConPermisosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el rol con id " + id + "."));

        Set<String> normalizados = request.permisos().stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if ("ADMIN".equals(rol.getCodigo()) && !normalizados.containsAll(PERMISOS_MINIMOS_ADMIN)) {
            throw new ReglaNegocioException(
                    "El rol ADMIN debe conservar todos los permisos nucleares de administracion y auditoria."
            );
        }

        List<Permiso> encontrados = normalizados.isEmpty()
                ? List.of()
                : permisoRepository.findByCodigoIn(normalizados);
        if (encontrados.size() != normalizados.size()) {
            Set<String> existentes = encontrados.stream().map(Permiso::getCodigo).collect(Collectors.toSet());
            Set<String> faltantes = new LinkedHashSet<>(normalizados);
            faltantes.removeAll(existentes);
            throw new SolicitudInvalidaException("Permisos inexistentes: " + faltantes);
        }

        rol.setPermisos(new LinkedHashSet<>(encontrados));
        Rol guardado = rolRepository.save(rol);

        auditoriaService.registrar(
                "ROL",
                guardado.getId(),
                "EDITAR_PERMISOS",
                ipHash,
                Map.of("rol", guardado.getCodigo(), "totalPermisos", encontrados.size())
        );
        return adminMapper.toRolResponse(guardado);
    }
}
