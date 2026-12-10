package pe.yarinal.crm.exception;

import java.time.Instant;

public class CuentaBloqueadaException extends RuntimeException {

    private final Instant bloqueadoHasta;

    public CuentaBloqueadaException(String mensaje, Instant bloqueadoHasta) {
        super(mensaje);
        this.bloqueadoHasta = bloqueadoHasta;
    }

    public Instant getBloqueadoHasta() {
        return bloqueadoHasta;
    }
}
