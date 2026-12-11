package pe.yarinal.crm.dto.lead.response;

public record FilaImportacionLeadDto(
        int numeroFila,
        String estado,
        String nombres,
        String apellidos,
        String email,
        String telefono,
        Long leadId,
        String detalle
) {
}
