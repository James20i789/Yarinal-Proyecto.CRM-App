package pe.yarinal.crm.service.filtro;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pe.yarinal.crm.dto.filtro.CondicionFiltroDto;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.dto.filtro.GrupoCondicionDto;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.OperadorFiltro;
import pe.yarinal.crm.entity.enums.OperadorLogicoFiltro;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;
import pe.yarinal.crm.exception.SolicitudInvalidaException;

class MotorFiltroUniversalTest {

    private final MotorFiltroUniversal motor = new MotorFiltroUniversal();

    @Test
    void debeValidarGruposAnidadosAndOrConTodosLosOperadoresYPropiedadesPersonalizadas() {
        PropiedadDef propNumero = new PropiedadDef();
        propNumero.setId(1L);
        propNumero.setEntidadTipo(EntidadPersonalizable.CONTACTO);
        propNumero.setCodigo("presupuesto_anual");
        propNumero.setTipoDato(TipoDatoPropiedad.NUMERO);
        propNumero.setFiltrable(true);
        propNumero.setActivo(true);

        PropiedadDef propLista = new PropiedadDef();
        propLista.setId(2L);
        propLista.setEntidadTipo(EntidadPersonalizable.CONTACTO);
        propLista.setCodigo("origen_referencia");
        propLista.setTipoDato(TipoDatoPropiedad.LISTA);
        propLista.setOpcionesJson(List.of("FERIA", "LINKEDIN", "WEB"));
        propLista.setFiltrable(true);
        propLista.setActivo(true);

        Map<String, PropiedadDef> props = Map.of(
                "presupuesto_anual", propNumero,
                "origen_referencia", propLista
        );

        GrupoCondicionDto subgrupoOr = new GrupoCondicionDto(
                OperadorLogicoFiltro.OR,
                List.of(
                        new CondicionFiltroDto("nombres", OperadorFiltro.EMPIEZA_CON, "Mar", null, null),
                        new CondicionFiltroDto("apellidos", OperadorFiltro.CONTIENE, "Villanueva", null, null),
                        new CondicionFiltroDto("cicloVida", OperadorFiltro.EN_LISTA, null, null, List.of("CLIENTE", "VIP".equals("X") ? "LEAD" : "SQL")),
                        new CondicionFiltroDto("prop:origen_referencia", OperadorFiltro.IGUAL, "LINKEDIN", null, null)
                ),
                List.of()
        );

        GrupoCondicionDto raizAnd = new GrupoCondicionDto(
                OperadorLogicoFiltro.AND,
                List.of(
                        new CondicionFiltroDto("totalComprasMonto", OperadorFiltro.ENTRE, "100.00", "50000.00", null),
                        new CondicionFiltroDto("fechaCreacion", OperadorFiltro.ULTIMOS_N_DIAS, "60", null, null),
                        new CondicionFiltroDto("cargo", OperadorFiltro.NO_ES_NULO, null, null, null),
                        new CondicionFiltroDto("prop:presupuesto_anual", OperadorFiltro.MAYOR, "5000", null, null)
                ),
                List.of(subgrupoOr)
        );

        assertThatCode(() -> motor.validarGrupo(
                raizAnd, CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, props
        )).doesNotThrowAnyException();
    }

    @Test
    void debeRechazarCamposFueraDeListaBlancaOperadoresIncompatiblesYProfundidadExcesiva() {
        GrupoCondicionDto campoIlegal = new GrupoCondicionDto(
                OperadorLogicoFiltro.AND,
                List.of(new CondicionFiltroDto("passwordHash", OperadorFiltro.IGUAL, "abc", null, null)),
                List.of()
        );
        assertThatThrownBy(() -> motor.validarGrupo(
                campoIlegal, CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, Map.of()
        )).isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("Campo de filtro no permitido");

        GrupoCondicionDto operadorIncompatible = new GrupoCondicionDto(
                OperadorLogicoFiltro.AND,
                List.of(new CondicionFiltroDto("anonimizado", OperadorFiltro.MAYOR, "true", null, null)),
                List.of()
        );
        assertThatThrownBy(() -> motor.validarGrupo(
                operadorIncompatible, CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, Map.of()
        )).isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("no es valido");

        GrupoCondicionDto propInexistente = new GrupoCondicionDto(
                OperadorLogicoFiltro.AND,
                List.of(new CondicionFiltroDto("prop:no_existe", OperadorFiltro.IGUAL, "x", null, null)),
                List.of()
        );
        assertThatThrownBy(() -> motor.validarGrupo(
                propInexistente, CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, Map.of()
        )).isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("Propiedad personalizada inexistente");

        // Profundidad > 4 niveles
        GrupoCondicionDto n5 = new GrupoCondicionDto(OperadorLogicoFiltro.AND, List.of(), List.of());
        GrupoCondicionDto n4 = new GrupoCondicionDto(OperadorLogicoFiltro.AND, List.of(), List.of(n5));
        GrupoCondicionDto n3 = new GrupoCondicionDto(OperadorLogicoFiltro.AND, List.of(), List.of(n4));
        GrupoCondicionDto n2 = new GrupoCondicionDto(OperadorLogicoFiltro.AND, List.of(), List.of(n3));
        GrupoCondicionDto n1 = new GrupoCondicionDto(OperadorLogicoFiltro.AND, List.of(), List.of(n2));

        assertThatThrownBy(() -> motor.validarGrupo(
                n1, CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, Map.of()
        )).isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("profundidad maxima");
    }

    @Test
    void debeValidarRangosDeNivel2EnFiltroRequest() {
        FiltroRequest rangoFechaInvalido = new FiltroRequest(
                null, null,
                Instant.parse("2026-12-10T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z"),
                null, null, null, null, null, null, null, null, null, null, null, 0, 20, null
        );
        assertThatThrownBy(() -> CrmFiltroSpecifications.validarRangosFiltro(rangoFechaInvalido))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("creadoDesde");

        FiltroRequest rangoMontoInvalido = new FiltroRequest(
                null, null, null, null,
                new BigDecimal("500.00"),
                new BigDecimal("100.00"),
                null, null, null, null, null, null, null, null, null, 0, 20, null
        );
        assertThatThrownBy(() -> CrmFiltroSpecifications.validarRangosFiltro(rangoMontoInvalido))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("montoMin");
    }
}
