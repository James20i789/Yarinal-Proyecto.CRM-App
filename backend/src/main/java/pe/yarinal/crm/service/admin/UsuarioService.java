package pe.yarinal.crm.service.admin;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.request.CambioPasswordAdminRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioActualizarRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioCrearRequest;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.RolRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;

@Service
public class UsuarioService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "username", "email", "nombreCompleto", "activo", "fechaCreacion", "ultimoAcceso")
    );

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminMapper adminMapper;
    private final AuditoriaService auditoriaService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AdminMapper adminMapper,
            AuditoriaService auditoriaService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminMapper = adminMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listar(
            String q,
            Boolean activo,
            String codigoRol,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, sort, CAMPOS_ORDEN, "id", Sort.Direction.ASC
        );

        Specification<Usuario> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (activo != null) {
                predicados.add(cb.equal(root.get("activo"), activo));
            }
            if (codigoRol != null && !codigoRol.isBlank()) {
                if (query != null) {
                    query.distinct(true);
                }
                Join<Usuario, Rol> joinRol = root.join("roles");
                predicados.add(cb.equal(cb.upper(joinRol.get("codigo")), codigoRol.trim().toUpperCase(Locale.ROOT)));
            }
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("username")), patron),
                        cb.like(cb.lower(root.get("nombreCompleto")), patron),
                        cb.like(cb.lower(root.get("email")), patron)
                ));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };

        Page<UsuarioResponse> pagina = usuarioRepository.findAll(spec, pageable)
                .map(adminMapper::toUsuarioResponse);
        return PageResponse.from(pagina);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = usuarioRepository.findConRolesYPermisosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));
        return adminMapper.toUsuarioResponse(usuario);
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCrearRequest request, String ipHash) {
        String usernameNorm = request.username().trim().toLowerCase(Locale.ROOT);
        String emailNorm = request.email().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByUsernameIgnoreCase(usernameNorm)) {
            throw new ConflictoNegocioException("Ya existe un usuario con el username '" + usernameNorm + "'.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(emailNorm)) {
            throw new ConflictoNegocioException("Ya existe un usuario registrado con ese correo electronico.");
        }

        Set<Rol> roles = resolverRoles(request.roles());

        Usuario usuario = new Usuario();
        usuario.setUsername(usernameNorm);
        usuario.setEmail(emailNorm);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setNombreCompleto(request.nombreCompleto().trim());
        usuario.setTelefono(limpiarTextoOpcional(request.telefono()));
        usuario.setActivo(request.activo());
        usuario.setRoles(roles);

        Usuario guardado = usuarioRepository.save(usuario);
        auditoriaService.registrar(
                "USUARIO",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of(
                        "username", guardado.getUsername(),
                        "activo", guardado.isActivo(),
                        "roles", guardado.getRoles().stream().map(Rol::getCodigo).sorted().toList()
                )
        );
        return adminMapper.toUsuarioResponse(guardado);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioActualizarRequest request, String ipHash) {
        Usuario usuario = usuarioRepository.findConRolesYPermisosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));

        String emailNorm = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(emailNorm, id)) {
            throw new ConflictoNegocioException("Ya existe otro usuario registrado con ese correo electronico.");
        }

        Long actualId = SecurityUtils.obtenerUsuarioIdActual().orElse(null);
        Set<Rol> nuevosRoles = resolverRoles(request.roles());
        boolean mantieneAdmin = nuevosRoles.stream().anyMatch(r -> "ADMIN".equals(r.getCodigo()));

        if (actualId != null && actualId.equals(id)) {
            if (!request.activo()) {
                throw new ReglaNegocioException("No puede desactivar su propia cuenta activa.");
            }
            boolean eraAdmin = usuario.getRoles().stream().anyMatch(r -> "ADMIN".equals(r.getCodigo()));
            if (eraAdmin && !mantieneAdmin) {
                throw new ReglaNegocioException("No puede revocar su propio rol ADMIN.");
            }
        }

        boolean cambioEstadoORoles = (usuario.isActivo() != request.activo())
                || !codigosRoles(usuario.getRoles()).equals(codigosRoles(nuevosRoles));

        usuario.setEmail(emailNorm);
        usuario.setNombreCompleto(request.nombreCompleto().trim());
        usuario.setTelefono(limpiarTextoOpcional(request.telefono()));
        usuario.setActivo(request.activo());
        usuario.setRoles(nuevosRoles);

        Usuario guardado = usuarioRepository.save(usuario);
        if (cambioEstadoORoles) {
            refreshTokenRepository.revocarActivosPorUsuario(id);
        }

        auditoriaService.registrar(
                "USUARIO",
                guardado.getId(),
                "EDITAR",
                ipHash,
                Map.of(
                        "activo", guardado.isActivo(),
                        "roles", guardado.getRoles().stream().map(Rol::getCodigo).sorted().toList()
                )
        );
        return adminMapper.toUsuarioResponse(guardado);
    }

    @Transactional
    public void cambiarPassword(Long id, CambioPasswordAdminRequest request, String ipHash) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));
        usuario.setPasswordHash(passwordEncoder.encode(request.nuevoPassword()));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);
        refreshTokenRepository.revocarActivosPorUsuario(id);

        auditoriaService.registrar("USUARIO", id, "RESET_PASSWORD", ipHash, Map.of());
    }

    @Transactional
    public UsuarioResponse desbloquear(Long id, String ipHash) {
        Usuario usuario = usuarioRepository.findConRolesYPermisosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar("USUARIO", id, "DESBLOQUEAR", ipHash, Map.of());
        return adminMapper.toUsuarioResponse(guardado);
    }

    private Set<Rol> resolverRoles(Set<String> codigosSolicitados) {
        Set<String> normalizados = codigosSolicitados.stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Rol> encontrados = rolRepository.findByCodigoIn(normalizados);
        if (encontrados.size() != normalizados.size()) {
            Set<String> existentes = encontrados.stream().map(Rol::getCodigo).collect(Collectors.toSet());
            Set<String> faltantes = new LinkedHashSet<>(normalizados);
            faltantes.removeAll(existentes);
            throw new SolicitudInvalidaException("Roles inexistentes: " + faltantes);
        }
        return new LinkedHashSet<>(encontrados);
    }

    private Set<String> codigosRoles(Set<Rol> roles) {
        return roles.stream().map(Rol::getCodigo).collect(Collectors.toSet());
    }

    private String limpiarTextoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
