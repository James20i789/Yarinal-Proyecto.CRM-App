package pe.yarinal.crm.dto.crm.response;

public record TelefonoContactoResponse(
        Long id,
        String telefono,
        String etiqueta,
        boolean principal
) {
}
