package pe.yarinal.crm.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.dto.lead.response.ReglaScoringLeadResponse;
import pe.yarinal.crm.entity.lead.EstadoHistorial;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.lead.ReglaScoringLead;

@Mapper
public interface LeadMapper {

    @Mapping(target = "nombreCompleto", expression = "java(lead.getNombreCompleto())")
    @Mapping(target = "propietarioId", source = "propietario.id")
    @Mapping(target = "propietarioNombre", source = "propietario.nombreCompleto")
    @Mapping(target = "equipoId", source = "equipo.id")
    @Mapping(target = "equipoNombre", source = "equipo.nombre")
    @Mapping(target = "contactoId", source = "contactoConvertido.id")
    @Mapping(target = "empresaId", source = "empresaConvertida.id")
    LeadResponse toLeadResponse(LeadProspecto lead);

    EstadoHistorialResponse toEstadoHistorialResponse(EstadoHistorial historial);

    ReglaScoringLeadResponse toReglaScoringResponse(ReglaScoringLead regla);
}
