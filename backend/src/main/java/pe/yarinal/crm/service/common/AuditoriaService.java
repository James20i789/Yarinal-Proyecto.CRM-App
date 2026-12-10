package pe.yarinal.crm.service.common;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.response.AuditoriaResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.Auditoria;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.AuditoriaRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;

@Service
public class AuditoriaService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "entidad", "accion", "username", "fecha")
    );

    private final AuditoriaRepository auditoriaRepository;
    private final AdminMapper adminMapper;

    public AuditoriaService(AuditoriaRepository auditoriaRepository, AdminMapper adminMapper) {
        this.auditoriaRepository = auditoriaRepository;
        this.adminMapper = adminMapper;
    }

    @Transactional
    public void registrar(
            String entidad,
            Long entidadId,
            String accion,
            String ipHash,
            Map<String, Object> cambios
    ) {
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
        registrarExplicito(
                entidad,
                entidadId,
                accion,
                actual != null ? actual.id() : null,
                actual != null ? actual.username() : null,
                ipHash,
                cambios
        );
    }

    @Transactional
    public void registrarExplicito(
            String entidad,
            Long entidadId,
            String accion,
            Long usuarioId,
            String username,
            String ipHash,
            Map<String, Object> cambios
    ) {
        Auditoria registro = new Auditoria();
        registro.setEntidad(entidad);
        registro.setEntidadId(entidadId);
        registro.setAccion(accion);
        registro.setUsuarioId(usuarioId);
        registro.setUsername(username);
        registro.setFecha(Instant.now());
        registro.setIpHash(ipHash);
        registro.setCambios(cambios);
        auditoriaRepository.save(registro);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditoriaResponse> buscar(
            String entidad,
            Long entidadId,
            String accion,
            Long usuarioId,
            Instant desde,
            Instant hasta,
            String q,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, sort, CAMPOS_ORDEN, "fecha", Sort.Direction.DESC
        );

        Specification<Auditoria> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (entidad != null && !entidad.isBlank()) {
                predicados.add(cb.equal(cb.upper(root.get("entidad")), entidad.trim().toUpperCase()));
            }
            if (entidadId != null) {
                predicados.add(cb.equal(root.get("entidadId"), entidadId));
            }
            if (accion != null && !accion.isBlank()) {
                predicados.add(cb.equal(cb.upper(root.get("accion")), accion.trim().toUpperCase()));
            }
            if (usuarioId != null) {
                predicados.add(cb.equal(root.get("usuarioId"), usuarioId));
            }
            if (desde != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            }
            if (hasta != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            }
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase() + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("entidad")), patron),
                        cb.like(cb.lower(root.get("accion")), patron),
                        cb.like(cb.lower(root.get("username")), patron)
                ));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };

        Page<AuditoriaResponse> pagina = auditoriaRepository.findAll(spec, pageable)
                .map(adminMapper::toAuditoriaResponse);
        return PageResponse.from(pagina);
    }
}
