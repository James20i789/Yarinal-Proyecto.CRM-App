package pe.yarinal.crm.service.filtro;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;
import pe.yarinal.crm.dto.filtro.CondicionFiltroDto;
import pe.yarinal.crm.dto.filtro.GrupoCondicionDto;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.crm.PropiedadValor;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.OperadorFiltro;
import pe.yarinal.crm.entity.enums.OperadorLogicoFiltro;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;
import pe.yarinal.crm.exception.SolicitudInvalidaException;

@Component
public class MotorFiltroUniversal {

    public static final String PREFIJO_PROPIEDAD = "prop:";
    private static final int MAX_PROFUNDIDAD_GRUPOS = 4;

    public void validarGrupo(
            GrupoCondicionDto grupo,
            Map<String, CampoFiltrableConfig> listaBlanca,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        if (grupo == null) {
            return;
        }
        validarGrupoInterno(grupo, listaBlanca, propiedadesFiltrables, 1);
    }

    public <T> Predicate construirPredicadoGrupo(
            GrupoCondicionDto grupo,
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            Map<String, CampoFiltrableConfig> listaBlanca,
            EntidadPersonalizable tipoEntidadPersonalizable,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        return evaluarGrupo(
                grupo,
                root,
                query,
                cb,
                listaBlanca,
                tipoEntidadPersonalizable,
                propiedadesFiltrables,
                1
        );
    }

    private void validarGrupoInterno(
            GrupoCondicionDto grupo,
            Map<String, CampoFiltrableConfig> listaBlanca,
            Map<String, PropiedadDef> propiedadesFiltrables,
            int profundidad
    ) {
        if (profundidad > MAX_PROFUNDIDAD_GRUPOS) {
            throw new SolicitudInvalidaException(
                    "El filtro avanzado supera la profundidad maxima de anidamiento (" + MAX_PROFUNDIDAD_GRUPOS + ")."
            );
        }
        if (grupo.operadorLogico() == null) {
            throw new SolicitudInvalidaException("Todo grupo de condiciones requiere operadorLogico (AND / OR).");
        }

        if (grupo.condiciones() != null) {
            for (CondicionFiltroDto c : grupo.condiciones()) {
                validarCondicion(c, listaBlanca, propiedadesFiltrables);
            }
        }
        if (grupo.grupos() != null) {
            for (GrupoCondicionDto sub : grupo.grupos()) {
                validarGrupoInterno(sub, listaBlanca, propiedadesFiltrables, profundidad + 1);
            }
        }
    }

    private void validarCondicion(
            CondicionFiltroDto c,
            Map<String, CampoFiltrableConfig> listaBlanca,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        if (c == null || c.campo() == null || c.campo().isBlank() || c.operador() == null) {
            throw new SolicitudInvalidaException("Cada condicion avanzada requiere 'campo' y 'operador'.");
        }
        String campo = c.campo().trim();
        if (campo.startsWith(PREFIJO_PROPIEDAD)) {
            String codigoProp = campo.substring(PREFIJO_PROPIEDAD.length()).trim().toLowerCase(Locale.ROOT);
            PropiedadDef def = propiedadesFiltrables.get(codigoProp);
            if (def == null || !def.isActivo() || !def.isFiltrable()) {
                throw new SolicitudInvalidaException(
                        "Propiedad personalizada inexistente o no filtrable: '" + codigoProp + "'."
                );
            }
            TipoCampoFiltro tipoEquiv = mapearTipoPropiedad(def.getTipoDato());
            validarOperadorYValores(campo, tipoEquiv, null, def.getOpcionesJson(), c);
            return;
        }

        CampoFiltrableConfig cfg = listaBlanca.get(campo);
        if (cfg == null) {
            throw new SolicitudInvalidaException(
                    "Campo de filtro no permitido: '" + campo + "'. Campos validos: " + listaBlanca.keySet()
            );
        }
        validarOperadorYValores(campo, cfg.tipo(), cfg.tipoEnum(), null, c);
    }

    private void validarOperadorYValores(
            String nombreCampo,
            TipoCampoFiltro tipo,
            Class<? extends Enum<?>> tipoEnum,
            List<String> opcionesLista,
            CondicionFiltroDto c
    ) {
        OperadorFiltro op = c.operador();
        if (!tipo.admite(op)) {
            throw new SolicitudInvalidaException(
                    "El operador " + op + " no es valido para el campo '" + nombreCampo + "' (" + tipo + ")."
            );
        }
        if (op == OperadorFiltro.ES_NULO || op == OperadorFiltro.NO_ES_NULO) {
            return;
        }
        if (op == OperadorFiltro.EN_LISTA) {
            if (c.valores() == null || c.valores().isEmpty()) {
                throw new SolicitudInvalidaException("El operador EN_LISTA requiere al menos un elemento en 'valores'.");
            }
            for (String item : c.valores()) {
                parsearValorSegunTipo(nombreCampo, tipo, tipoEnum, opcionesLista, item);
            }
            return;
        }
        if (op == OperadorFiltro.ULTIMOS_N_DIAS) {
            int dias = parsearDiasPositivos(nombreCampo, c.valor());
            if (dias < 1) {
                throw new SolicitudInvalidaException("ULTIMOS_N_DIAS requiere un entero positivo.");
            }
            return;
        }
        parsearValorSegunTipo(nombreCampo, tipo, tipoEnum, opcionesLista, c.valor());
        if (op == OperadorFiltro.ENTRE) {
            parsearValorSegunTipo(nombreCampo, tipo, tipoEnum, opcionesLista, c.valorHasta());
        }
    }

    private <T> Predicate evaluarGrupo(
            GrupoCondicionDto grupo,
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            Map<String, CampoFiltrableConfig> listaBlanca,
            EntidadPersonalizable tipoEntidadPersonalizable,
            Map<String, PropiedadDef> propiedadesFiltrables,
            int profundidad
    ) {
        if (profundidad > MAX_PROFUNDIDAD_GRUPOS) {
            throw new SolicitudInvalidaException(
                    "El filtro avanzado supera la profundidad maxima de anidamiento (" + MAX_PROFUNDIDAD_GRUPOS + ")."
            );
        }
        List<Predicate> predicados = new ArrayList<>();

        if (grupo.condiciones() != null) {
            for (CondicionFiltroDto condicion : grupo.condiciones()) {
                predicados.add(evaluarCondicion(
                        condicion,
                        root,
                        query,
                        cb,
                        listaBlanca,
                        tipoEntidadPersonalizable,
                        propiedadesFiltrables
                ));
            }
        }
        if (grupo.grupos() != null) {
            for (GrupoCondicionDto subgrupo : grupo.grupos()) {
                predicados.add(evaluarGrupo(
                        subgrupo,
                        root,
                        query,
                        cb,
                        listaBlanca,
                        tipoEntidadPersonalizable,
                        propiedadesFiltrables,
                        profundidad + 1
                ));
            }
        }

        if (predicados.isEmpty()) {
            return cb.conjunction();
        }
        Predicate[] arreglo = predicados.toArray(Predicate[]::new);
        return grupo.operadorLogico() == OperadorLogicoFiltro.OR
                ? cb.or(arreglo)
                : cb.and(arreglo);
    }

    private <T> Predicate evaluarCondicion(
            CondicionFiltroDto c,
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            Map<String, CampoFiltrableConfig> listaBlanca,
            EntidadPersonalizable tipoEntidadPersonalizable,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        validarCondicion(c, listaBlanca, propiedadesFiltrables);
        String campo = c.campo().trim();

        if (campo.startsWith(PREFIJO_PROPIEDAD)) {
            if (query == null || tipoEntidadPersonalizable == null) {
                throw new SolicitudInvalidaException("Esta entidad no soporta propiedades personalizadas.");
            }
            String codigoProp = campo.substring(PREFIJO_PROPIEDAD.length()).trim().toLowerCase(Locale.ROOT);
            PropiedadDef def = propiedadesFiltrables.get(codigoProp);
            return evaluarCondicionPropiedadPersonalizada(
                    c, def, tipoEntidadPersonalizable, root, query, cb
            );
        }

        CampoFiltrableConfig cfg = listaBlanca.get(campo);
        Path<?> path = resolverRuta(root, cfg.rutaJpa());
        return construirPredicadoTipado(campo, cfg.tipo(), cfg.tipoEnum(), null, path, c, cb);
    }

    private <T> Predicate evaluarCondicionPropiedadPersonalizada(
            CondicionFiltroDto c,
            PropiedadDef def,
            EntidadPersonalizable tipoEntidad,
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb
    ) {
        TipoCampoFiltro tipoEquiv = mapearTipoPropiedad(def.getTipoDato());
        String columnaValor = columnaValorPorTipo(def.getTipoDato());
        OperadorFiltro op = c.operador();

        Subquery<Long> sub = query.subquery(Long.class);
        Root<PropiedadValor> pv = sub.from(PropiedadValor.class);
        sub.select(pv.get("id"));

        Predicate baseVinculo = cb.and(
                cb.equal(pv.get("definicion").get("id"), def.getId()),
                cb.equal(pv.get("entidadTipo"), tipoEntidad),
                cb.equal(pv.get("entidadId"), root.get("id"))
        );

        if (op == OperadorFiltro.ES_NULO) {
            sub.where(cb.and(baseVinculo, cb.isNotNull(pv.get(columnaValor))));
            return cb.not(cb.exists(sub));
        }
        if (op == OperadorFiltro.NO_ES_NULO) {
            sub.where(cb.and(baseVinculo, cb.isNotNull(pv.get(columnaValor))));
            return cb.exists(sub);
        }
        if (op == OperadorFiltro.DISTINTO) {
            CondicionFiltroDto condicionIgual = new CondicionFiltroDto(
                    c.campo(), OperadorFiltro.IGUAL, c.valor(), null, null
            );
            Predicate coincideIgual = construirPredicadoTipado(
                    c.campo(), tipoEquiv, null, def.getOpcionesJson(), pv.get(columnaValor), condicionIgual, cb
            );
            sub.where(cb.and(baseVinculo, coincideIgual));
            return cb.not(cb.exists(sub));
        }

        Predicate predicadoValor = construirPredicadoTipado(
                c.campo(), tipoEquiv, null, def.getOpcionesJson(), pv.get(columnaValor), c, cb
        );
        sub.where(cb.and(baseVinculo, predicadoValor));
        return cb.exists(sub);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Predicate construirPredicadoTipado(
            String nombreCampo,
            TipoCampoFiltro tipo,
            Class<? extends Enum<?>> tipoEnum,
            List<String> opcionesLista,
            Path<?> path,
            CondicionFiltroDto c,
            CriteriaBuilder cb
    ) {
        OperadorFiltro op = c.operador();
        if (op == OperadorFiltro.ES_NULO) {
            return cb.isNull(path);
        }
        if (op == OperadorFiltro.NO_ES_NULO) {
            return cb.isNotNull(path);
        }

        return switch (tipo) {
            case TEXTO -> construirPredicadoTexto(nombreCampo, opcionesLista, (Expression<String>) path, c, cb);
            case NUMERO_ENTERO -> construirPredicadoComparable(
                    (Expression<Long>) path,
                    op,
                    op == OperadorFiltro.EN_LISTA ? null : parsearLong(nombreCampo, c.valor()),
                    op == OperadorFiltro.ENTRE ? parsearLong(nombreCampo, c.valorHasta()) : null,
                    op == OperadorFiltro.EN_LISTA
                            ? c.valores().stream().map(v -> parsearLong(nombreCampo, v)).toList()
                            : null,
                    cb
            );
            case DECIMAL -> construirPredicadoComparable(
                    (Expression<BigDecimal>) path,
                    op,
                    parsearDecimal(nombreCampo, c.valor()),
                    op == OperadorFiltro.ENTRE ? parsearDecimal(nombreCampo, c.valorHasta()) : null,
                    null,
                    cb
            );
            case BOOLEANO -> {
                Boolean val = parsearBooleano(nombreCampo, c.valor());
                yield op == OperadorFiltro.IGUAL
                        ? cb.equal(path, val)
                        : cb.or(cb.isNull(path), cb.notEqual(path, val));
            }
            case FECHA_LOCAL -> {
                Expression<LocalDate> expr = (Expression<LocalDate>) path;
                if (op == OperadorFiltro.ULTIMOS_N_DIAS) {
                    int dias = parsearDiasPositivos(nombreCampo, c.valor());
                    LocalDate corte = LocalDate.now(ZoneOffset.UTC).minusDays(dias);
                    yield cb.greaterThanOrEqualTo(expr, corte);
                }
                yield construirPredicadoComparable(
                        expr,
                        op,
                        parsearFechaLocal(nombreCampo, c.valor()),
                        op == OperadorFiltro.ENTRE ? parsearFechaLocal(nombreCampo, c.valorHasta()) : null,
                        null,
                        cb
                );
            }
            case INSTANTE_UTC -> {
                Expression<Instant> expr = (Expression<Instant>) path;
                if (op == OperadorFiltro.ULTIMOS_N_DIAS) {
                    int dias = parsearDiasPositivos(nombreCampo, c.valor());
                    Instant corte = Instant.now().minus(dias, ChronoUnit.DAYS);
                    yield cb.greaterThanOrEqualTo(expr, corte);
                }
                yield construirPredicadoComparable(
                        expr,
                        op,
                        parsearInstante(nombreCampo, c.valor()),
                        op == OperadorFiltro.ENTRE ? parsearInstante(nombreCampo, c.valorHasta()) : null,
                        null,
                        cb
                );
            }
            case ENUM -> {
                if (op == OperadorFiltro.EN_LISTA) {
                    List<Enum> listaEnums = c.valores().stream()
                            .map(v -> (Enum) parsearEnum(nombreCampo, tipoEnum, v))
                            .toList();
                    yield path.in(listaEnums);
                }
                Enum valEnum = (Enum) parsearEnum(nombreCampo, tipoEnum, c.valor());
                yield op == OperadorFiltro.IGUAL
                        ? cb.equal(path, valEnum)
                        : cb.or(cb.isNull(path), cb.notEqual(path, valEnum));
            }
        };
    }

    private Predicate construirPredicadoTexto(
            String nombreCampo,
            List<String> opcionesLista,
            Expression<String> expr,
            CondicionFiltroDto c,
            CriteriaBuilder cb
    ) {
        OperadorFiltro op = c.operador();
        if (op == OperadorFiltro.EN_LISTA) {
            List<String> normalizados = c.valores().stream()
                    .map(v -> validarTexto(nombreCampo, opcionesLista, v).toLowerCase(Locale.ROOT))
                    .toList();
            return cb.lower(expr).in(normalizados);
        }

        String texto = validarTexto(nombreCampo, opcionesLista, c.valor());
        String minuscula = texto.toLowerCase(Locale.ROOT);

        return switch (op) {
            case IGUAL -> cb.equal(cb.lower(expr), minuscula);
            case DISTINTO -> cb.or(cb.isNull(expr), cb.notEqual(cb.lower(expr), minuscula));
            case CONTIENE -> cb.like(cb.lower(expr), "%" + escaparLike(minuscula) + "%", '\\');
            case EMPIEZA_CON -> cb.like(cb.lower(expr), escaparLike(minuscula) + "%", '\\');
            default -> throw new SolicitudInvalidaException("Operador de texto no soportado: " + op);
        };
    }

    private <Y extends Comparable<? super Y>> Predicate construirPredicadoComparable(
            Expression<Y> expr,
            OperadorFiltro op,
            Y v1,
            Y v2,
            List<Y> lista,
            CriteriaBuilder cb
    ) {
        return switch (op) {
            case IGUAL -> cb.equal(expr, v1);
            case DISTINTO -> cb.or(cb.isNull(expr), cb.notEqual(expr, v1));
            case MAYOR -> cb.greaterThan(expr, v1);
            case MENOR -> cb.lessThan(expr, v1);
            case ENTRE -> {
                if (v1.compareTo(v2) > 0) {
                    throw new SolicitudInvalidaException("En el operador ENTRE, 'valor' no puede superar a 'valorHasta'.");
                }
                yield cb.between(expr, v1, v2);
            }
            case EN_LISTA -> expr.in(lista);
            default -> throw new SolicitudInvalidaException("Operador comparable no soportado: " + op);
        };
    }

    private Path<?> resolverRuta(Root<?> root, String rutaJpa) {
        String[] segmentos = rutaJpa.split("\\.");
        if (segmentos.length == 1) {
            return root.get(segmentos[0]);
        }
        From<?, ?> actual = root;
        for (int i = 0; i < segmentos.length - 1; i++) {
            actual = actual.join(segmentos[i], JoinType.LEFT);
        }
        return actual.get(segmentos[segmentos.length - 1]);
    }

    private TipoCampoFiltro mapearTipoPropiedad(TipoDatoPropiedad tipoDato) {
        return switch (tipoDato) {
            case TEXTO, LISTA -> TipoCampoFiltro.TEXTO;
            case NUMERO -> TipoCampoFiltro.DECIMAL;
            case FECHA -> TipoCampoFiltro.FECHA_LOCAL;
            case BOOLEANO -> TipoCampoFiltro.BOOLEANO;
        };
    }

    private String columnaValorPorTipo(TipoDatoPropiedad tipoDato) {
        return switch (tipoDato) {
            case TEXTO, LISTA -> "valorTexto";
            case NUMERO -> "valorNumero";
            case FECHA -> "valorFecha";
            case BOOLEANO -> "valorBooleano";
        };
    }

    private Object parsearValorSegunTipo(
            String campo,
            TipoCampoFiltro tipo,
            Class<? extends Enum<?>> tipoEnum,
            List<String> opcionesLista,
            String crudo
    ) {
        return switch (tipo) {
            case TEXTO -> validarTexto(campo, opcionesLista, crudo);
            case NUMERO_ENTERO -> parsearLong(campo, crudo);
            case DECIMAL -> parsearDecimal(campo, crudo);
            case BOOLEANO -> parsearBooleano(campo, crudo);
            case FECHA_LOCAL -> parsearFechaLocal(campo, crudo);
            case INSTANTE_UTC -> parsearInstante(campo, crudo);
            case ENUM -> parsearEnum(campo, tipoEnum, crudo);
        };
    }

    private String validarTexto(String campo, List<String> opcionesLista, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere un valor de texto no vacio.");
        }
        String limpio = crudo.trim();
        if (opcionesLista != null && !opcionesLista.isEmpty()) {
            boolean coincide = opcionesLista.stream().anyMatch(op -> op.equalsIgnoreCase(limpio));
            if (!coincide) {
                throw new SolicitudInvalidaException(
                        "El valor '" + limpio + "' no pertenece a las opciones permitidas de '" + campo + "'."
                );
            }
        }
        return limpio;
    }

    private Long parsearLong(String campo, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere un numero entero.");
        }
        try {
            return Long.valueOf(crudo.trim());
        } catch (NumberFormatException ex) {
            throw new SolicitudInvalidaException("Valor entero invalido para '" + campo + "': " + crudo);
        }
    }

    private BigDecimal parsearDecimal(String campo, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere un numero decimal.");
        }
        try {
            return new BigDecimal(crudo.trim());
        } catch (NumberFormatException ex) {
            throw new SolicitudInvalidaException("Valor decimal invalido para '" + campo + "': " + crudo);
        }
    }

    private Boolean parsearBooleano(String campo, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere 'true' o 'false'.");
        }
        String norm = crudo.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(norm)) {
            return Boolean.TRUE;
        }
        if ("false".equals(norm)) {
            return Boolean.FALSE;
        }
        throw new SolicitudInvalidaException("Valor booleano invalido para '" + campo + "': " + crudo);
    }

    private LocalDate parsearFechaLocal(String campo, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere una fecha ISO (YYYY-MM-DD).");
        }
        try {
            return LocalDate.parse(crudo.trim());
        } catch (DateTimeParseException ex) {
            throw new SolicitudInvalidaException("Fecha ISO invalida para '" + campo + "': " + crudo);
        }
    }

    private Instant parsearInstante(String campo, String crudo) {
        if (crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("El campo '" + campo + "' requiere fecha-hora ISO-8601 UTC.");
        }
        String texto = crudo.trim();
        try {
            return Instant.parse(texto);
        } catch (DateTimeParseException ex) {
            try {
                return LocalDate.parse(texto).atStartOfDay().toInstant(ZoneOffset.UTC);
            } catch (DateTimeParseException ex2) {
                throw new SolicitudInvalidaException("Fecha-hora UTC invalida para '" + campo + "': " + crudo);
            }
        }
    }

    private int parsearDiasPositivos(String campo, String crudo) {
        Long val = parsearLong(campo, crudo);
        if (val < 1 || val > 3650) {
            throw new SolicitudInvalidaException("La cantidad de dias en '" + campo + "' debe estar entre 1 y 3650.");
        }
        return val.intValue();
    }

    private Enum<?> parsearEnum(String campo, Class<? extends Enum<?>> tipoEnum, String crudo) {
        if (tipoEnum == null || crudo == null || crudo.isBlank()) {
            throw new SolicitudInvalidaException("Valor enumerado requerido para '" + campo + "'.");
        }
        String buscado = crudo.trim();
        for (Enum<?> constante : tipoEnum.getEnumConstants()) {
            if (constante.name().equalsIgnoreCase(buscado)) {
                return constante;
            }
        }
        throw new SolicitudInvalidaException("Valor no reconocido para '" + campo + "': " + crudo);
    }

    private String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
