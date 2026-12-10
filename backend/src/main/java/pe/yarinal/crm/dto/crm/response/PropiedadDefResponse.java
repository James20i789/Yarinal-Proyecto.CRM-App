package pe.yarinal.crm.dto.crm.response;

import java.util.List;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;

public record PropiedadDefResponse(
        Long id,
        EntidadPersonalizable entidadTipo,
        String codigo,
        String etiqueta,
        TipoDatoPropiedad tipoDato,
        boolean obligatorio,
        boolean filtrable,
        List<String> opcionesJson,
        boolean activo
) {
}
