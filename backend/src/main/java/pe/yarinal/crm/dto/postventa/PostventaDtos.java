package pe.yarinal.crm.dto.postventa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import pe.yarinal.crm.entity.enums.EstadoTicket;
import pe.yarinal.crm.entity.enums.PrioridadTicket;

public final class PostventaDtos {

    private PostventaDtos() {
    }

    public record TicketRequest(
            @NotBlank @Size(max = 200) String asunto,
            @Size(max = 2000) String descripcion,
            @Size(max = 60) String categoria,
            @NotNull PrioridadTicket prioridad,
            Long contactoId,
            Long empresaId,
            Long pedidoId,
            Long responsableId
    ) {
    }

    public record CambioEstadoTicketRequest(
            @NotNull EstadoTicket estado,
            @Size(max = 1000) String comentario
    ) {
    }

    public record TicketResponse(
            Long id,
            String codigoDocumento,
            String asunto,
            String descripcion,
            String categoria,
            PrioridadTicket prioridad,
            EstadoTicket estado,
            Long contactoId,
            String contactoNombre,
            Long empresaId,
            String empresaNombre,
            Long pedidoId,
            String pedidoCodigo,
            Long responsableId,
            String responsableNombre,
            Instant limiteRespuesta,
            Instant limiteResolucion,
            Instant primeraRespuestaEn,
            Instant resueltoEn,
            Instant cerradoEn,
            boolean slaPausado,
            Instant slaPausadoDesde,
            Long slaPausaSegundos,
            boolean slaRespuestaVencido,
            boolean slaResolucionVencido,
            String resolucionDetalle,
            Instant fechaCreacion
    ) {
    }
}
