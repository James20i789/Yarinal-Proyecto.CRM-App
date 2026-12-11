package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import pe.yarinal.crm.dto.filtro.GrupoCondicionDto;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;

public record FiltroLeadRequest(
        @Size(max = 150)
        String q,
        EstadoLead estado,
        FuenteLead fuente,
        @Size(max = 100)
        String utmSource,
        @Size(max = 120)
        String utmCampaign,
        Integer scoreMin,
        Integer scoreMax,
        Long propietarioId,
        Long equipoId,
        Instant creadoDesde,
        Instant creadoHasta,
        @Min(1) @Max(3650)
        Integer creadoUltimosDias,
        @Min(1) @Max(3650)
        Integer sinActividadDias,
        Boolean archivado,
        @Valid
        GrupoCondicionDto grupoAvanzado,
        @Min(0)
        Integer page,
        @Min(1) @Max(100)
        Integer size,
        @Size(max = 60)
        String sort
) {

    public int paginaEfectiva() {
        return page != null ? page : 0;
    }

    public int tamanoEfectivo() {
        return size != null ? size : 20;
    }
}
