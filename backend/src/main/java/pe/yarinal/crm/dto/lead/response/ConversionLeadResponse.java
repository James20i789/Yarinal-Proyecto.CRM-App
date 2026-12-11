package pe.yarinal.crm.dto.lead.response;

public record ConversionLeadResponse(
        LeadResponse lead,
        Long contactoId,
        Long empresaId,
        boolean contactoCreado,
        boolean empresaCreada
) {
}
