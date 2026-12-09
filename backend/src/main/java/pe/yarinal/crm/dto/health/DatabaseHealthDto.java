package pe.yarinal.crm.dto.health;

public record DatabaseHealthDto(
        String estado,
        String motor,
        long latenciaMs
) {
}
