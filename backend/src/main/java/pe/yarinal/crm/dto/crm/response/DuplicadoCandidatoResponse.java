package pe.yarinal.crm.dto.crm.response;

import java.util.List;

public record DuplicadoCandidatoResponse(
        Long id,
        String identificadorPrincipal,
        String descripcion,
        List<String> motivosCoincidencia
) {
}
