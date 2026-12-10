package pe.yarinal.crm.dto.crm.response;

public record DireccionResponse(
        Long id,
        String tipo,
        String linea,
        String ciudad,
        String region,
        String pais,
        String codigoPostal,
        boolean principal
) {
}
