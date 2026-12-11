package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import pe.yarinal.crm.entity.enums.FuenteLead;

public record ImportacionCsvLeadRequest(
        @NotBlank(message = "El contenido CSV es obligatorio.")
        @Size(max = 200000, message = "El contenido CSV excede el tamano maximo permitido por lote.")
        String contenidoCsv,

        @Size(max = 1)
        String delimitador,

        Map<String, String> mapeoColumnas,

        FuenteLead fuentePorDefecto,

        Long equipoId,

        boolean asignarRoundRobin,

        boolean omitirDuplicados
) {
}
