package pe.yarinal.crm.controller.pipeline;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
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
import pe.yarinal.crm.controller.tarea.TareaController;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.pipeline.response.TableroKanbanResponse;
import pe.yarinal.crm.dto.tarea.response.MisTareasHoyResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.pipeline.OportunidadService;
import pe.yarinal.crm.service.pipeline.PipelineService;
import pe.yarinal.crm.service.tarea.TareaService;

@WebMvcTest(controllers = {PipelineController.class, OportunidadController.class, TareaController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class PipelineTareasRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "GERENTE_VENTAS", Set.of("PIPELINE:LEER", "PIPELINE:CREAR", "PIPELINE:EDITAR", "PIPELINE:ELIMINAR", "ACTIVIDAD:LEER", "ACTIVIDAD:CREAR", "ACTIVIDAD:EDITAR"),
            "VENDEDOR", Set.of("PIPELINE:LEER", "PIPELINE:CREAR", "PIPELINE:EDITAR", "ACTIVIDAD:LEER", "ACTIVIDAD:CREAR", "ACTIVIDAD:EDITAR"),
            "SOLO_LECTURA", Set.of("PIPELINE:LEER", "ACTIVIDAD:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private PipelineService pipelineService;

    @MockitoBean
    private OportunidadService oportunidadService;

    @MockitoBean
    private TareaService tareaService;

    @Test
    void soloLecturaPuedeConsultarKanbanYMisTareasPeroRecibe403AlCrearOEditar() throws Exception {
        String token = emitirToken("lectura", "SOLO_LECTURA");

        when(oportunidadService.obtenerTableroKanban(any())).thenReturn(
                new TableroKanbanResponse(1L, "Principal", 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, List.of())
        );
        when(tareaService.obtenerMisTareasHoy(any())).thenReturn(
                new MisTareasHoyResponse(1L, "Solo Lectura", 0, 0, 0, List.of(), List.of(), List.of())
        );

        mockMvc.perform(get("/api/v1/oportunidades/kanban").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tareas/mis-tareas-hoy").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/oportunidades")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Demo","pipelineId":1,"etapaId":1,"monto":1000}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/tareas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Llamar","tipo":"LLAMADA","prioridad":"ALTA","fechaVencimiento":"2026-12-15T12:00:00Z"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void vendedorPuedeMoverEtapaPeroSoloGerenteOAdminPuedenReabrirOportunidad() throws Exception {
        String tokenVendedor = emitirToken("vendedor", "VENDEDOR");
        String tokenGerente = emitirToken("gerente", "GERENTE_VENTAS");

        OportunidadResponse opResp = new OportunidadResponse(
                1L, "Demo", 1L, "Principal", 2L, "Calificacion", 2,
                null, null, null, null, null,
                new BigDecimal("10000.00"), "PEN", new BigDecimal("25.00"), new BigDecimal("2500.00"),
                null, null, EstadoOportunidad.ABIERTA, null, null, null,
                3L, "Diego Quispe", null, null, null,
                Instant.now(), Instant.now(), false, Instant.now(), Instant.now()
        );
        when(oportunidadService.moverEtapa(eq(1L), any())).thenReturn(opResp);
        when(oportunidadService.reabrirOportunidad(eq(1L), any())).thenReturn(opResp);

        mockMvc.perform(patch("/api/v1/oportunidades/1/mover-etapa")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etapaDestinoId\":2}"))
                .andExpect(status().isOk());

        // VENDEDOR no tiene PIPELINE:ELIMINAR -> 403 al reabrir
        mockMvc.perform(post("/api/v1/oportunidades/1/reabrir")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etapaDestinoId\":1,\"motivo\":\"Reintentar\"}"))
                .andExpect(status().isForbidden());

        // GERENTE_VENTAS si tiene PIPELINE:ELIMINAR -> 200 al reabrir
        mockMvc.perform(post("/api/v1/oportunidades/1/reabrir")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etapaDestinoId\":1,\"motivo\":\"Aprobado gerencia\"}"))
                .andExpect(status().isOk());
    }

    private String emitirToken(String username, String rolCodigo) {
        Usuario u = new Usuario();
        u.setId(10L);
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
