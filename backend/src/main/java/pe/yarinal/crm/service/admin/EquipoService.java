package pe.yarinal.crm.service.admin;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.request.ActualizarMiembrosEquipoRequest;
import pe.yarinal.crm.dto.admin.request.EquipoMiembroItemRequest;
import pe.yarinal.crm.dto.admin.request.EquipoRequest;
import pe.yarinal.crm.dto.admin.response.EquipoResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.EquipoMiembro;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;

@Service
public class EquipoService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "nombre", "activo", "fechaCreacion")
    );

    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AdminMapper adminMapper;
    private final AuditoriaService auditoriaService;

    public EquipoService(
            EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository,
            AdminMapper adminMapper,
            AuditoriaService auditoriaService
    ) {
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.adminMapper = adminMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public PageResponse<EquipoResponse> listar(String q, Boolean activo, int page, int size, String sort) {
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, sort, CAMPOS_ORDEN, "nombre", Sort.Direction.ASC
        );

        Specification<Equipo> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (activo != null) {
                predicados.add(cb.equal(root.get("activo"), activo));
            }
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), patron),
                        cb.like(cb.lower(root.get("descripcion")), patron)
                ));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };

        Page<EquipoResponse> pagina = equipoRepository.findAll(spec, pageable)
                .map(adminMapper::toEquipoResponse);
        return PageResponse.from(pagina);
    }

    @Transactional(readOnly = true)
    public EquipoResponse obtenerPorId(Long id) {
        Equipo equipo = equipoRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo con id " + id + "."));
        return adminMapper.toEquipoResponse(equipo);
    }

    @Transactional
    public EquipoResponse crear(EquipoRequest request, String ipHash) {
        String nombreLimpio = request.nombre().trim();
        if (equipoRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new ConflictoNegocioException("Ya existe un equipo con el nombre '" + nombreLimpio + "'.");
        }

        Equipo equipo = new Equipo();
        equipo.setNombre(nombreLimpio);
        equipo.setDescripcion(limpiarOpcional(request.descripcion()));
        equipo.setActivo(request.activo());

        Equipo guardado = equipoRepository.save(equipo);
        auditoriaService.registrar(
                "EQUIPO",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of("nombre", guardado.getNombre(), "activo", guardado.isActivo())
        );
        return adminMapper.toEquipoResponse(guardado);
    }

    @Transactional
    public EquipoResponse actualizar(Long id, EquipoRequest request, String ipHash) {
        Equipo equipo = equipoRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo con id " + id + "."));

        String nombreLimpio = request.nombre().trim();
        if (equipoRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id)) {
            throw new ConflictoNegocioException("Ya existe otro equipo con el nombre '" + nombreLimpio + "'.");
        }

        equipo.setNombre(nombreLimpio);
        equipo.setDescripcion(limpiarOpcional(request.descripcion()));
        equipo.setActivo(request.activo());

        Equipo guardado = equipoRepository.save(equipo);
        auditoriaService.registrar(
                "EQUIPO",
                guardado.getId(),
                "EDITAR",
                ipHash,
                Map.of("nombre", guardado.getNombre(), "activo", guardado.isActivo())
        );
        return adminMapper.toEquipoResponse(guardado);
    }

    @Transactional
    public EquipoResponse actualizarMiembros(Long id, ActualizarMiembrosEquipoRequest request, String ipHash) {
        Equipo equipo = equipoRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo con id " + id + "."));

        Set<Long> idsSolicitados = new HashSet<>();
        for (EquipoMiembroItemRequest item : request.miembros()) {
            if (!idsSolicitados.add(item.usuarioId())) {
                throw new SolicitudInvalidaException(
                        "El usuario con id " + item.usuarioId() + " aparece duplicado en la solicitud."
                );
            }
        }

        Map<Long, Usuario> usuariosPorId = new HashMap<>();
        if (!idsSolicitados.isEmpty()) {
            for (Usuario u : usuarioRepository.findAllById(idsSolicitados)) {
                usuariosPorId.put(u.getId(), u);
            }
            if (usuariosPorId.size() != idsSolicitados.size()) {
                Set<Long> faltantes = new HashSet<>(idsSolicitados);
                faltantes.removeAll(usuariosPorId.keySet());
                throw new RecursoNoEncontradoException("Usuarios no encontrados: " + faltantes);
            }
        }

        equipo.getMiembros().removeIf(m -> !idsSolicitados.contains(m.getUsuario().getId()));

        Map<Long, EquipoMiembro> existentes = new HashMap<>();
        for (EquipoMiembro miembro : equipo.getMiembros()) {
            existentes.put(miembro.getUsuario().getId(), miembro);
        }

        Instant ahora = Instant.now();
        for (EquipoMiembroItemRequest item : request.miembros()) {
            EquipoMiembro miembro = existentes.get(item.usuarioId());
            if (miembro != null) {
                miembro.setEsLider(item.esLider());
                miembro.setOrden(item.orden());
            } else {
                EquipoMiembro nuevo = new EquipoMiembro();
                nuevo.setEquipo(equipo);
                nuevo.setUsuario(usuariosPorId.get(item.usuarioId()));
                nuevo.setEsLider(item.esLider());
                nuevo.setOrden(item.orden());
                nuevo.setFechaIngreso(ahora);
                equipo.getMiembros().add(nuevo);
            }
        }

        if (equipo.getUltimoAsignado() != null
                && !idsSolicitados.contains(equipo.getUltimoAsignado().getId())) {
            equipo.setUltimoAsignado(null);
        }

        Equipo guardado = equipoRepository.save(equipo);
        auditoriaService.registrar(
                "EQUIPO",
                guardado.getId(),
                "EDITAR_MIEMBROS",
                ipHash,
                Map.of("totalMiembros", guardado.getMiembros().size())
        );
        return adminMapper.toEquipoResponse(guardado);
    }

    private String limpiarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
