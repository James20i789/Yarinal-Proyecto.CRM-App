package pe.yarinal.crm.exception;

public class LimiteTasaExcedidoException extends RuntimeException {

    private final long reintentarEnSegundos;

    public LimiteTasaExcedidoException(String message, long reintentarEnSegundos) {
        super(message);
        this.reintentarEnSegundos = reintentarEnSegundos;
    }

    public long getReintentarEnSegundos() {
        return reintentarEnSegundos;
    }
}
