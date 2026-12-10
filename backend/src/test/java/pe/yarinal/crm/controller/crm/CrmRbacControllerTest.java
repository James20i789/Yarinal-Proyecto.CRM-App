package pe.yarinal.crm.controller.crm;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.PropiedadDefResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.crm.CatalogoCrmService;
import pe.yarinal.crm.service.crm.ContactoService;
import pe.yarinal.crm.service.crm.EmpresaService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.SegmentacionRfmService;
import pe.yarinal.crm.service.crm.VistaSegmentoService;

@WebMvcTest(controllers = {
        ContactoController.class,
        EmpresaController.class,
        CatalogoCrmController.class,
        VistaSegmentoController.class
})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class CrmRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "ADMIN", Set.of("ADMIN:EDITAR", "CRM:LEER", "CRM:CREAR", "CRM:EDITAR", "CRM:ELIMINAR", "CRM:EXPORTAR"),
            "GERENTE_VENTAS", Set.of("CRM:LEER", "CRM:CREAR", "CRM:EDITAR", "CRM:ELIMINAR", "CRM:EXPORTAR"),
            "VENDEDOR", Set.of("CRM:LEER", "CRM:CREAR", "CRM:EDITAR"),
            "SOLO_LECTURA", Set.of("CRM:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ContactoService contactoService;

    @MockitoBean
    private EmpresaService empresaService;

    @MockitoBean
    private CatalogoCrmService catalogoCrmService;

    @MockitoBean
    private VistaSegmentoService vistaSegmentoService;

    @MockitoBean
    private LineaTiempoCrmService lineaTiempoService;

    @MockitoBean
    private SegmentacionRfmService segmentacionRfmService;

    @Test
    void debeRespetarMatrizRbacEnLecturaCreacionAnonimizacionExportacionYPropiedadesAdmin() throws Exception {
        ContactoResponse dto = new ContactoResponse(
                10L, "Mariana", "Villanueva", "Mariana Villanueva", null, null, "Jefa", null,
                CanalPreferido.EMAIL, CicloVidaCrm.CLIENTE, SegmentoRfm.VIP, 3L, "Diego Quispe",
                null, "mariana@agro.pe", null, List.of(), List.of(), List.of(), List.of(), List.of(),
                Map.of(), Instant.now(), null, 5, new BigDecimal("12500.00"), false, false,
                Instant.now(), Instant.now()
        );
        when(contactoService.buscar(any())).thenReturn(
                PageResponse.from(new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1))
        );
        when(contactoService.crear(any(), any())).thenReturn(dto);
        when(contactoService.anonimizar(any(), any())).thenReturn(dto);
        when(contactoService.exportarCsv(any())).thenReturn("id,nombres\n10,Mariana\n");
        when(catalogoCrmService.crearDefinicionPropiedad(any(), any())).thenReturn(
                new PropiedadDefResponse(1L, EntidadPersonalizable.CONTACTO, "sector_clave", "Sector",
                        TipoDatoPropiedad.TEXTO, false, true, null, true)
        );

        String bearerLectura = emitirBearer(7L, "lectura", "SOLO_LECTURA");
        String bearerVendedor = emitirBearer(3L, "vendedor", "VENDEDOR");
        String bearerGerente = emitirBearer(2L, "gerente", "GERENTE_VENTAS");
        String bearerAdmin = emitirBearer(1L, "admin", "ADMIN");

        // SOLO_LECTURA puede buscar con motor universal pero no crear
        mockMvc.perform(post("/api/v1/crm/contactos/buscar")
                        .header(HttpHeaders.AUTHORIZATION, bearerLectura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"q\":\"Mariana\",\"page\":0,\"size\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        String jsonCrear = """
                {
                  "nombres": "Mariana",
                  "apellidos": "Villanueva",
                  "emails": [{"email": "mariana@agro.pe", "principal": true}]
                }
                """;
        mockMvc.perform(post("/api/v1/crm/contactos")
                        .header(HttpHeaders.AUTHORIZATION, bearerLectura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonCrear))
                .andExpect(status().isForbidden());

        // VENDEDOR puede crear contactos pero no anonimizar, exportar ni crear propiedades personalizadas
        mockMvc.perform(post("/api/v1/crm/contactos")
                        .header(HttpHeaders.AUTHORIZATION, bearerVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonCrear))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/v1/crm/contactos/10"));

        mockMvc.perform(post("/api/v1/crm/contactos/10/anonimizar")
                        .header(HttpHeaders.AUTHORIZATION, bearerVendedor))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/crm/contactos/exportar-csv")
                        .header(HttpHeaders.AUTHORIZATION, bearerVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // GERENTE_VENTAS puede anonimizar y exportar CSV, pero solo ADMIN define propiedades personalizadas
        mockMvc.perform(post("/api/v1/crm/contactos/10/anonimizar")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/crm/contactos/exportar-csv")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("contactos.csv")))
                .andExpect(content().string(containsString("10,Mariana")));

        String jsonPropiedad = """
                {
                  "entidadTipo": "CONTACTO",
                  "codigo": "sector_clave",
                  "etiqueta": "Sector Clave",
                  "tipoDato": "TEXTO",
                  "obligatorio": false,
                  "filtrable": true,
                  "activo": true
                }
                """;
        mockMvc.perform(post("/api/v1/crm/propiedades")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPropiedad))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/crm/propiedades")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPropiedad))
                .andExpect(status().isCreated());
    }

    @Test
    void debeRetornar400ProblemDetailAnteValidacionesIncumplidasEnDtosYFiltros() throws Exception {
        String bearerAdmin = emitirBearer(1L, "admin", "ADMIN");

        mockMvc.perform(post("/api/v1/crm/contactos")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"\",\"apellidos\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores").isArray());

        mockMvc.perform(post("/api/v1/crm/etiquetas")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"VIP\",\"color\":\"rojo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/crm/contactos/buscar")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/crm/contactos"))
                .andExpect(status().isUnauthorized());
    }

    private String emitirBearer(Long id, String username, String codigoRol) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(codigoRol);
        for (String cod : PERMISOS_POR_ROL.get(codigoRol)) {
            String[] partes = cod.split(":");
            Permiso p = new Permiso();
            p.setCodigo(cod);
            p.setModulo(ModuloPermiso.valueOf(partes[0]));
            p.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(p);
        }
        Usuario u = new Usuario();
        u.setId(id);
        u.setUsername(username);
        u.getRoles().add(rol);
        return "Bearer " + jwtService.emitirAccessToken(u).token();
    }
}
