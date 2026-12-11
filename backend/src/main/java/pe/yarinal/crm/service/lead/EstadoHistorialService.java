package pe.yarinal.crm.service.lead;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;
import pe.yarinal.crm.entity.lead.EstadoHistorial;
import pe.yarinal.crm.mapper.LeadMapper;
import pe.yarinal.crm.repository.lead.EstadoHistorialRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class EstadoHistorialService {

    private final EstadoHistorialRepository historialRepository;
    private final LeadMapper leadMapper;

    public EstadoHistorialService(EstadoHistorialRepository historialRepository, LeadMapper leadMapper) {
        this.historialRepository = historialRepository;
        this.leadMapper = leadMapper;
    }

    @Transactional
    public void registrarTransicion(
            EntidadEstadoHistorial entidadTipo,
            Long entidadId,
            String estadoAnterior,
            String estadoNuevo,
            String motivo
    ) {
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
        EstadoHistorial reg = new EstadoHistorial();
        reg.setEntidadTipo(entidadTipo);
        reg.setEntidadId(entidadId);
        reg.setEstadoAnterior(estadoAnterior);
        reg.setEstadoNuevo(estadoNuevo);
        reg.setMotivo(NormalizacionCrmUtils.limpiarOpcional(motivo));
        reg.setUsuarioId(actual != null ? actual.id() : null);
        reg.setUsername(actual != null ? actual.username() : "publico");
        reg.setFechaCambio(Instant.now());
        historialRepository.save(reg);
    }

    @Transactional(readOnly = true)
    public List<EstadoHistorialResponse> listarHistorial(EntidadEstadoHistorial entidadTipo, Long entidadId) {
        return historialRepository
                .findByEntidadTipoAndEntidadIdOrderByFechaCambioDescIdDesc(entidadTipo, entidadId)
                .stream()
                .map(leadMapper::toEstadoHistorialResponse)
                .toList();
    }
}
