package pe.yarinal.crm.controller.lead;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.lead.response.LeadPublicoResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.exception.LimiteTasaExcedidoException;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.lead.LeadImportacionCsvService;
import pe.yarinal.crm.service.lead.LeadScoringService;
import pe.yarinal.crm.service.lead.LeadService;

@WebMvcTest(controllers = {LeadController.class, PublicLeadController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class LeadRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "VENDEDOR", Set.of("LEAD:LEER", "LEAD:CREAR", "LEAD:EDITAR"),
            "ALMACENERO", Set.of("INVENTARIO:LEER"),
            "SOLO_LECTURA", Set.of("LEAD:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private LeadService leadService;

    @MockitoBean
    private LeadImportacionCsvService importacionCsvService;

    @MockitoBean
    private LeadScoringService scoringService;

    @Test
    void endpointPublicoDeLeadsDebePermitirAccesoSinJwtYDevolver429AlSuperarLimite() throws Exception {
        when(leadService.crearDesdeFormularioPublico(any(), anyString(), anyString()))
                .thenReturn(new LeadPublicoResponse(10L, "OK", Instant.now()));

        String payload = """
                {
                  "nombres": "Sofia",
                  "apellidos": "Mendez",
                  "email": "sofia@cliente.pe",
                  "utmSource": "landing"
                }
                """;

        mockMvc.perform(post("/api/v1/public/leads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenciaId").value(10));

        when(leadService.crearDesdeFormularioPublico(any(), anyString(), anyString()))
                .thenThrow(new LimiteTasaExcedidoException("Limite excedido", 45));

        mockMvc.perform(post("/api/v1/public/leads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.reintentarEnSegundos").value(45));
    }

    @Test
    void rbacDebeBloquearAlmaceneroYRestringirEscrituraASoloLectura() throws Exception {
        when(leadService.buscar(any()))
                .thenReturn(PageResponse.from(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0)));

        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara("ALMACENERO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara("SOLO_LECTURA")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara("SOLO_LECTURA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombres":"Test","apellidos":"User","email":"t@x.pe"}
                                """))
                .andExpect(status().isForbidden());
    }

    private String tokenPara(String codigoRol) {
        Usuario u = new Usuario();
        u.setId(99L);
        u.setUsername(codigoRol.toLowerCase());
        u.setEmail(codigoRol.toLowerCase() + "@yarinal.pe");
        u.setNombreCompleto("Usuario " + codigoRol);

        Rol rol = new Rol();
        rol.setCodigo(codigoRol);
        for (String codPermiso : PERMISOS_POR_ROL.get(codigoRol)) {
            String[] partes = codPermiso.split(":");
            Permiso p = new Permiso();
            p.setCodigo(codPermiso);
            p.setModulo(ModuloPermiso.valueOf(partes[0]));
            p.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(p);
        }
        u.getRoles().add(rol);
        return jwtService.emitirAccessToken(u).token();
    }
}
