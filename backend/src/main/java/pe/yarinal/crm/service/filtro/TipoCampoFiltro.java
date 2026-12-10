package pe.yarinal.crm.service.filtro;

import java.util.EnumSet;
import java.util.Set;
import pe.yarinal.crm.entity.enums.OperadorFiltro;

public enum TipoCampoFiltro {
    TEXTO(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.CONTIENE,
            OperadorFiltro.EMPIEZA_CON,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO,
            OperadorFiltro.EN_LISTA
    )),
    NUMERO_ENTERO(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.MAYOR,
            OperadorFiltro.MENOR,
            OperadorFiltro.ENTRE,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO,
            OperadorFiltro.EN_LISTA
    )),
    DECIMAL(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.MAYOR,
            OperadorFiltro.MENOR,
            OperadorFiltro.ENTRE,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO
    )),
    BOOLEANO(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO
    )),
    FECHA_LOCAL(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.MAYOR,
            OperadorFiltro.MENOR,
            OperadorFiltro.ENTRE,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO,
            OperadorFiltro.ULTIMOS_N_DIAS
    )),
    INSTANTE_UTC(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.MAYOR,
            OperadorFiltro.MENOR,
            OperadorFiltro.ENTRE,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO,
            OperadorFiltro.ULTIMOS_N_DIAS
    )),
    ENUM(EnumSet.of(
            OperadorFiltro.IGUAL,
            OperadorFiltro.DISTINTO,
            OperadorFiltro.ES_NULO,
            OperadorFiltro.NO_ES_NULO,
            OperadorFiltro.EN_LISTA
    ));

    private final Set<OperadorFiltro> operadoresPermitidos;

    TipoCampoFiltro(Set<OperadorFiltro> operadoresPermitidos) {
        this.operadoresPermitidos = Set.copyOf(operadoresPermitidos);
    }

    public boolean admite(OperadorFiltro operador) {
        return operadoresPermitidos.contains(operador);
    }

    public Set<OperadorFiltro> getOperadoresPermitidos() {
        return operadoresPermitidos;
    }
}
