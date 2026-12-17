package pe.yarinal.crm.controller.reporte;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.controller.automatizacion.AutomatizacionController;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.ResumenCicloAutomatizacionResponse;
import pe.yarinal.crm.dto.reporte.ReporteDtos.DashboardComercialResponse;
import pe.yarinal.crm.dto.reporte.ReporteDtos.KpisComercialesResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.automatizacion.AutomatizacionService;
import pe.yarinal.crm.service.reporte.ReporteService;

@WebMvcTest(controllers = {AutomatizacionController.class, ReporteController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class AutomatizacionReporteRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "ADMIN", Set.of(
                    "AUTOMATIZACION:LEER", "AUTOMATIZACION:CREAR", "AUTOMATIZACION:EDITAR", "AUTOMATIZACION:ELIMINAR",
                    "REPORTE:LEER", "REPORTE:EXPORTAR"
            ),
            "GERENTE_VENTAS", Set.of(
                    "AUTOMATIZACION:LEER", "AUTOMATIZACION:CREAR", "AUTOMATIZACION:EDITAR",
                    "REPORTE:LEER", "REPORTE:EXPORTAR"
            ),
            "VENDEDOR", Set.of("REPORTE:LEER"),
            "SOLO_LECTURA", Set.of("AUTOMATIZACION:LEER", "REPORTE:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AutomatizacionService automatizacionService;

    @MockitoBean
    private ReporteService reporteService;

    @Test
    void respetaMatrizRbacEnAutomatizacionReportesYExportacionCsv() throws Exception {
        String tokenAdmin = emitirToken("admin", "ADMIN");
        String tokenGerente = emitirToken("gerente", "GERENTE_VENTAS");
        String tokenVendedor = emitirToken("vendedor", "VENDEDOR");
        String tokenLectura = emitirToken("lectura", "SOLO_LECTURA");

        when(automatizacionService.listarReglas()).thenReturn(List.of());
        when(automatizacionService.ejecutarCicloProgramado()).thenReturn(
                new ResumenCicloAutomatizacionResponse(4, 0, 0, 0, 0, Instant.now())
        );
        doNothing().when(automatizacionService).eliminarRegla(1L);

        when(reporteService.obtenerDashboardComercial(any(), any())).thenReturn(new DashboardComercialResponse(
                LocalDate.now().minusDays(30),
                LocalDate.now(),
                new KpisComercialesResponse(10, 4, new BigDecimal("40.00"), 3, 1, new BigDecimal("75.00"),
                        new BigDecimal("5.50"), new BigDecimal("12000.00"), new BigDecimal("8500.00")),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()
        ));
        when(reporteService.exportarCsv(any(), any(), any(), any())).thenReturn("seccion,clave,cantidad,monto\n");

        // 1. VENDEDOR consulta dashboard comercial (200), pero no puede exportar CSV (403) ni ver reglas M5 (403)
        mockMvc.perform(get("/api/v1/reportes/comercial").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reportes/exportar-csv?tipo=COMERCIAL").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/automatizacion/reglas").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());

        // 2. SOLO_LECTURA ve reglas M5 (200), pero no puede disparar ciclo (403) ni exportar CSV (403)
        mockMvc.perform(get("/api/v1/automatizacion/reglas").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/automatizacion/ejecutar-ciclo").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reportes/exportar-csv?tipo=COBRANZA").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isForbidden());

        // 3. GERENTE_VENTAS ejecuta ciclo (200) y exporta CSV (200), pero no puede eliminar reglas (403)
        mockMvc.perform(post("/api/v1/automatizacion/ejecutar-ciclo").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reportes/exportar-csv?tipo=COMERCIAL").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/automatizacion/reglas/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente))
                .andExpect(status().isForbidden());

        // 4. ADMIN puede eliminar reglas (204)
        mockMvc.perform(delete("/api/v1/automatizacion/reglas/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }

    private String emitirToken(String username, String rolCodigo) {
        Usuario u = new Usuario();
        u.setId(50L);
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
