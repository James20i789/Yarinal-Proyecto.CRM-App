package pe.yarinal.crm.entity.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Maquina de estados explicita del Lead (M1).
 * Toda transicion invalida debe devolver 409 Conflict.
 */
public enum EstadoLead {
    NUEVO,
    CONTACTADO,
    CALIFICADO,
    DESCARTADO,
    CONVERTIDO;

    public Set<EstadoLead> transicionesPermitidas() {
        return switch (this) {
            case NUEVO -> EnumSet.of(CONTACTADO, CALIFICADO, DESCARTADO);
            case CONTACTADO -> EnumSet.of(CALIFICADO, DESCARTADO);
            case CALIFICADO -> EnumSet.of(DESCARTADO, CONVERTIDO);
            case DESCARTADO -> EnumSet.of(NUEVO);
            case CONVERTIDO -> EnumSet.noneOf(EstadoLead.class);
        };
    }

    public boolean puedeTransicionarA(EstadoLead destino) {
        return destino != null && transicionesPermitidas().contains(destino);
    }
}
