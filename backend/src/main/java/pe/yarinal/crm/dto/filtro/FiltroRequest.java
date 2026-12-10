package pe.yarinal.crm.dto.filtro;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;

public record FiltroRequest(
        // Nivel 1: simple (texto, estado/ciclo de vida y orden por columna)
        @Size(max = 150)
        String q,
        CicloVidaCrm cicloVida,

        // Nivel 2: combinado
        Instant creadoDesde,
        Instant creadoHasta,
        @DecimalMin("0.00")
        BigDecimal montoMin,
        @DecimalMin("0.00")
        BigDecimal montoMax,
        Long propietarioId,
        Long equipoId,
        List<Long> etiquetaIds,
        SegmentoRfm segmentoRfm,
        TamanoEmpresa tamanoEmpresa,
        Boolean archivado,
        @Min(1) @Max(3650)
        Integer creadoUltimosDias,
        @Min(1) @Max(3650)
        Integer sinActividadDias,

        // Nivel 3: grupos de condiciones AND/OR anidados (incluye prop:<codigo>)
        @Valid
        GrupoCondicionDto grupoAvanzado,

        // Paginacion y ordenamiento en servidor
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
