package pe.yarinal.crm.service.crm;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.NotaTimelineRequest;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.entity.crm.Actividad;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.crm.ActividadRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.PaginacionUtils;

@Service
public class LineaTiempoCrmService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "fechaEvento", "tipo")
    );

    private final ActividadRepository actividadRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final CrmMapper crmMapper;

    public LineaTiempoCrmService(
            ActividadRepository actividadRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            CrmMapper crmMapper
    ) {
        this.actividadRepository = actividadRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.crmMapper = crmMapper;
    }

    @Transactional
    public ActividadTimelineResponse registrarEvento(
            TipoActividad tipo,
            EntidadActividad entidadTipo,
            Long entidadId,
            Long contactoId,
            Long empresaId,
            String resumen,
            String detalle,
            Map<String, Object> metadata
    ) {
        Instant ahora = Instant.now();
        Long contactoEfectivoId = contactoId;
        Long empresaEfectivaId = empresaId;

        // Verificacion explicita de integridad referencial polimorfica en el servicio
        if (entidadTipo == EntidadActividad.CONTACTO) {
            Contacto c = contactoRepository.findById(entidadId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el contacto con id " + entidadId + " para asociar la actividad."
                    ));
            c.setUltimaActividadEn(ahora);
            contactoEfectivoId = c.getId();
        } else if (entidadTipo == EntidadActividad.EMPRESA) {
            Empresa e = empresaRepository.findById(entidadId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe la empresa con id " + entidadId + " para asociar la actividad."
                    ));
            e.setUltimaActividadEn(ahora);
            empresaEfectivaId = e.getId();
        } else if (entidadId == null || entidadId <= 0) {
            throw new SolicitudInvalidaException("Identificador de entidad invalido para la actividad.");
        }

        if (contactoEfectivoId != null && entidadTipo != EntidadActividad.CONTACTO) {
            final Long idContactoRef = contactoEfectivoId;
            Contacto vinculado = contactoRepository.findById(idContactoRef)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el contacto vinculado con id " + idContactoRef + "."
                    ));
            vinculado.setUltimaActividadEn(ahora);
        }
        if (empresaEfectivaId != null && entidadTipo != EntidadActividad.EMPRESA) {
            final Long idEmpresaRef = empresaEfectivaId;
            Empresa vinculada = empresaRepository.findById(idEmpresaRef)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe la empresa vinculada con id " + idEmpresaRef + "."
                    ));
            vinculada.setUltimaActividadEn(ahora);
        }

        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);

        Actividad actividad = new Actividad();
        actividad.setTipo(tipo);
        actividad.setEntidadTipo(entidadTipo);
        actividad.setEntidadId(entidadId);
        actividad.setContactoId(contactoEfectivoId);
        actividad.setEmpresaId(empresaEfectivaId);
        actividad.setResumen(resumen.trim());
        actividad.setDetalle(NormalizacionCrmUtils.limpiarOpcional(detalle));
        actividad.setMetadata(metadata);
        actividad.setUsuarioId(actual != null ? actual.id() : null);
        actividad.setUsername(actual != null ? actual.username() : null);
        actividad.setFechaEvento(ahora);

        return crmMapper.toActividadResponse(actividadRepository.save(actividad));
    }

    @Transactional
    public ActividadTimelineResponse agregarNotaContacto(Long contactoId, NotaTimelineRequest request) {
        Contacto contacto = contactoRepository.findConDetalleById(contactoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + contactoId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                contacto.getPropietario() != null ? contacto.getPropietario().getId() : null
        );
        return registrarEvento(
                TipoActividad.NOTA,
                EntidadActividad.CONTACTO,
                contactoId,
                contactoId,
                null,
                request.resumen(),
                request.detalle(),
                null
        );
    }

    @Transactional
    public ActividadTimelineResponse agregarNotaEmpresa(Long empresaId, NotaTimelineRequest request) {
        Empresa empresa = empresaRepository.findConDetalleById(empresaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + empresaId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                empresa.getPropietario() != null ? empresa.getPropietario().getId() : null
        );
        return registrarEvento(
                TipoActividad.NOTA,
                EntidadActividad.EMPRESA,
                empresaId,
                null,
                empresaId,
                request.resumen(),
                request.detalle(),
                null
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<ActividadTimelineResponse> listarPorContacto(Long contactoId, int page, int size) {
        Contacto contacto = contactoRepository.findConDetalleById(contactoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + contactoId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                contacto.getPropietario() != null ? contacto.getPropietario().getId() : null
        );
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, null, CAMPOS_ORDEN, "fechaEvento", Sort.Direction.DESC
        );
        Page<ActividadTimelineResponse> pagina = actividadRepository
                .findByContactoIdOrderByFechaEventoDescIdDesc(contactoId, pageable)
                .map(crmMapper::toActividadResponse);
        return PageResponse.from(pagina);
    }

    @Transactional(readOnly = true)
    public PageResponse<ActividadTimelineResponse> listarPorEmpresa(Long empresaId, int page, int size) {
        Empresa empresa = empresaRepository.findConDetalleById(empresaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + empresaId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                empresa.getPropietario() != null ? empresa.getPropietario().getId() : null
        );
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, null, CAMPOS_ORDEN, "fechaEvento", Sort.Direction.DESC
        );
        Page<ActividadTimelineResponse> pagina = actividadRepository
                .findByEmpresaIdOrderByFechaEventoDescIdDesc(empresaId, pageable)
                .map(crmMapper::toActividadResponse);
        return PageResponse.from(pagina);
    }
}
