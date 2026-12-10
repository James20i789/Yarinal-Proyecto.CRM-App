package pe.yarinal.crm.dto.crm.response;

public record EmailContactoResponse(
        Long id,
        String email,
        boolean principal
) {
}
