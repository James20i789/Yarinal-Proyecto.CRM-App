package pe.yarinal.crm.controller.facturacion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.controller.postventa.PostventaController;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.AntiguedadSaldosResponse;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.FacturaResponse;
import pe.yarinal.crm.dto.postventa.PostventaDtos.TicketResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.EstadoFactura;
import pe.yarinal.crm.entity.enums.EstadoTicket;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.entity.enums.PrioridadTicket;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.facturacion.FacturacionService;
import pe.yarinal.crm.service.postventa.PostventaService;

@WebMvcTest(controllers = {FacturacionController.class, PostventaController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class FacturacionPostventaRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "GERENTE_VENTAS", Set.of("FACTURACION:LEER", "FACTURACION:CREAR", "FACTURACION:ELIMINAR", "FACTURACION:EXPORTAR", "POSTVENTA:LEER"),
            "SOPORTE", Set.of("FACTURACION:LEER", "POSTVENTA:LEER", "POSTVENTA:CREAR", "POSTVENTA:EDITAR"),
            "VENDEDOR", Set.of("FACTURACION:LEER", "POSTVENTA:LEER", "POSTVENTA:CREAR"),
            "SOLO_LECTURA", Set.of("FACTURACION:LEER", "POSTVENTA:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FacturacionService facturacionService;

    @MockitoBean
    private PostventaService postventaService;

    @Test
    void respetaMatrizRbacEnFacturacionPagosAnulacionYTicketsSla() throws Exception {
        String tokenGerente = emitirToken("gerente", "GERENTE_VENTAS");
        String tokenSoporte = emitirToken("soporte", "SOPORTE");
        String tokenVendedor = emitirToken("vendedor", "VENDEDOR");
        String tokenLectura = emitirToken("lectura", "SOLO_LECTURA");

        when(facturacionService.obtenerAntiguedadSaldos(any())).thenReturn(new AntiguedadSaldosResponse(
                LocalDate.now(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of()
        ));
        when(facturacionService.anularFactura(eq(1L), any())).thenReturn(new FacturaResponse(
                1L, "B001-000001", 10L, "PED01-000010", null, null, null, null,
                EstadoFactura.ANULADA, "PEN", LocalDate.now(), LocalDate.now().plusDays(30),
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO,
                null, "Error digitacion", Instant.now(), List.of(), Instant.now()
        ));
        TicketResponse ticketMock = new TicketResponse(
                1L, "TKT01-000001", "Incidencia", null, "SOPORTE_TECNICO", PrioridadTicket.ALTA,
                EstadoTicket.EN_PROCESO, 1L, "Cliente", null, null, null, null, 1L, "Soporte",
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200),
                Instant.now(), null, null, false, null, 0L, false, false, null, Instant.now()
        );
        when(postventaService.crearTicket(any())).thenReturn(ticketMock);
        when(postventaService.cambiarEstado(eq(1L), any())).thenReturn(ticketMock);

        // 1. SOLO_LECTURA consulta antiguedad de saldos (200) pero no puede emitir facturas (403) ni abrir tickets (403)
        mockMvc.perform(get("/api/v1/facturacion/cuentas-por-cobrar/antiguedad")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/facturacion/facturas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pedidoId\":1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"asunto\":\"Falla\",\"prioridad\":\"ALTA\",\"contactoId\":1}"))
                .andExpect(status().isForbidden());

        // 2. VENDEDOR puede crear ticket (201), pero no cambiar estado de ticket (403) ni registrar pagos (403)
        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"asunto\":\"Garantia equipo\",\"prioridad\":\"MEDIA\",\"contactoId\":1}"))
                .andExpect(status().isCreated());
        mockMvc.perform(patch("/api/v1/tickets/1/estado")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_PROCESO\",\"comentario\":\"Atendiendo\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/facturacion/facturas/1/pagos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"detalles\":[{\"metodo\":\"EFECTIVO\",\"monto\":100.00}]}"))
                .andExpect(status().isForbidden());

        // 3. SOPORTE puede cambiar estado de ticket (200), pero no anular facturas (403)
        mockMvc.perform(patch("/api/v1/tickets/1/estado")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSoporte)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_PROCESO\",\"comentario\":\"Revision\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/facturacion/facturas/1/anular")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSoporte)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Anulacion no autorizada\",\"revertirStock\":true}"))
                .andExpect(status().isForbidden());

        // 4. GERENTE_VENTAS puede anular factura (200), pero no crear tickets de soporte (403)
        mockMvc.perform(post("/api/v1/facturacion/facturas/1/anular")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Devolucion autorizada\",\"revertirStock\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"asunto\":\"Consulta\",\"prioridad\":\"BAJA\",\"contactoId\":1}"))
                .andExpect(status().isForbidden());
    }

    private String emitirToken(String username, String rolCodigo) {
        Usuario u = new Usuario();
        u.setId(40L);
        u.setUsername(username);
        u.setEmail(username + "@yarinal.pe");
        u.setNombreCompleto(username);
        u.setActivo(true);

        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(rolCodigo);
        rol.setNombre(rolCodigo);

        for (String pCod : PERMISOS_POR_ROL.get(rolCodigo)) {
            String[] partes = pCod.split(":");
            Permiso p = new Permiso();
            p.setCodigo(pCod);
            p.setModulo(ModuloPermiso.valueOf(partes[0]));
            p.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(p);
        }
        u.getRoles().add(rol);
        return jwtService.emitirAccessToken(u).token();
    }
}
