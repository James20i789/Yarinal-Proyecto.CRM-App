package pe.yarinal.crm.service.crm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.EmailContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.TelefonoContactoItemRequest;
import pe.yarinal.crm.dto.crm.response.ContactoFicha360Response;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaFicha360Response;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResumenResponse;
import pe.yarinal.crm.dto.crm.response.ResumenOperativo360Dto;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Consentimiento;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.ContactoEmail;
import pe.yarinal.crm.entity.crm.ContactoEmpresa;
import pe.yarinal.crm.entity.crm.ContactoTelefono;
import pe.yarinal.crm.entity.crm.Direccion;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.Etiqueta;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.admin.ParametroSistemaRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ActividadRepository;
import pe.yarinal.crm.repository.crm.ConsentimientoRepository;
import pe.yarinal.crm.repository.crm.ContactoEmpresaRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.crm.PropiedadValorRepository;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.filtro.MotorFiltroUniversal;

@ExtendWith(MockitoExtension.class)
class CrmCoreServicesTest {

    private final CrmMapper crmMapper = Mappers.getMapper(CrmMapper.class);

    @Mock
    private ContactoRepository contactoRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private ContactoEmpresaRepository contactoEmpresaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ConsentimientoRepository consentimientoRepository;

    @Mock
    private ActividadRepository actividadRepository;

    @Mock
    private PropiedadValorRepository propiedadValorRepository;

    @Mock
    private ParametroSistemaRepository parametroRepository;

    @Mock
    private CatalogoCrmService catalogoCrmService;

    @Mock
    private LineaTiempoCrmService lineaTiempoService;

    @Mock
    private AuditoriaService auditoriaService;

    private SegmentacionRfmService rfmService;
    private ContactoService contactoService;
    private EmpresaService empresaService;

    @BeforeEach
    void setUp() {
        MotorFiltroUniversal motorFiltro = new MotorFiltroUniversal();
        rfmService = new SegmentacionRfmService(parametroRepository, contactoRepository, auditoriaService);
        contactoService = new ContactoService(
                contactoRepository,
                empresaRepository,
                usuarioRepository,
                consentimientoRepository,
                actividadRepository,
                propiedadValorRepository,
                catalogoCrmService,
                rfmService,
                lineaTiempoService,
                motorFiltro,
                crmMapper,
                auditoriaService
        );
        empresaService = new EmpresaService(
                empresaRepository,
                contactoEmpresaRepository,
                usuarioRepository,
                actividadRepository,
                propiedadValorRepository,
                catalogoCrmService,
                lineaTiempoService,
                motorFiltro,
                crmMapper,
                auditoriaService
        );
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void crearContactoDebeNormalizarCanalesRechazarDuplicadosYRestringirCarteraDeVendedor() {
        autenticarComo(3L, "vendedor", Set.of("VENDEDOR"));
        Usuario vendedor = new Usuario();
        vendedor.setId(3L);
        vendedor.setNombreCompleto("Diego Quispe");

        when(contactoRepository.buscarPosiblesDuplicados(anyBoolean(), any(), anyBoolean(), any(), any(), any(), any()))
                .thenReturn(List.of());
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(vendedor));
        when(catalogoCrmService.resolverEtiquetas(any())).thenReturn(Set.of());
        when(contactoRepository.save(any(Contacto.class))).thenAnswer(inv -> {
            Contacto c = inv.getArgument(0);
            c.setId(50L);
            return c;
        });
        when(catalogoCrmService.sincronizarValoresEntidad(eqEntidad(), any(), any())).thenReturn(Map.of());

        ContactoRequest req = new ContactoRequest(
                "Lucia",
                "Ramos",
                TipoDocumentoIdentidad.DNI,
                "44556677",
                "Gerente",
                LocalDate.of(1990, 5, 10),
                CanalPreferido.WHATSAPP,
                CicloVidaCrm.MQL,
                99L, // aunque envie otro propietarioId, VENDEDOR queda asignado a su propia cartera (3L)
                "Cliente potencial",
                List.of(new EmailContactoItemRequest(" Lucia.Ramos@Empresa.PE ", true)),
                List.of(new TelefonoContactoItemRequest("+51 (999) 888-777", "Movil", true)),
                List.of(),
                List.of(),
                Set.of(),
                Map.of()
        );

        ContactoResponse creado = contactoService.crear(req, "ip-1");

        assertThat(creado.id()).isEqualTo(50L);
        assertThat(creado.propietarioId()).isEqualTo(3L);
        assertThat(creado.emailPrincipal()).isEqualTo("Lucia.Ramos@Empresa.PE");
        assertThat(creado.segmentoRfm()).isEqualTo(SegmentoRfm.NUEVO);

        // Si intenta leer un contacto cuyo propietario es otro vendedor (id=8), recibe 403
        Usuario otroVendedor = new Usuario();
        otroVendedor.setId(8L);
        Contacto ajeno = new Contacto();
        ajeno.setId(77L);
        ajeno.setPropietario(otroVendedor);
        when(contactoRepository.findConDetalleById(77L)).thenReturn(Optional.of(ajeno));

        assertThatThrownBy(() -> contactoService.obtenerPorId(77L))
                .isInstanceOf(AccessDeniedException.class);

        // Si existe un duplicado por email o telefono normalizado, devuelve 409 ConflictoNegocioException
        Contacto existente = new Contacto();
        existente.setId(12L);
        when(contactoRepository.buscarPosiblesDuplicados(anyBoolean(), any(), anyBoolean(), any(), any(), any(), any()))
                .thenReturn(List.of(existente));

        assertThatThrownBy(() -> contactoService.crear(req, "ip-1"))
                .isInstanceOf(ConflictoNegocioException.class)
                .hasMessageContaining("id=12");
    }

    @Test
    void fusionarContactosDebeConsolidarCanalesComprasYRecalcularRfmVip() {
        autenticarComo(1L, "admin", Set.of("ADMIN"));
        Instant ahora = Instant.now();

        Contacto maestro = new Contacto();
        maestro.setId(10L);
        maestro.setNombres("Mariana");
        maestro.setApellidos("Villanueva");
        maestro.setCicloVida(CicloVidaCrm.CLIENTE);
        maestro.setTotalComprasCant(2);
        maestro.setTotalComprasMonto(new BigDecimal("3200.00"));
        maestro.setUltimaCompraEn(ahora.minus(10, ChronoUnit.DAYS));
        ContactoEmail em1 = new ContactoEmail();
        em1.setContacto(maestro);
        em1.setEmail("mariana@agro.pe");
        em1.setEmailNorm("mariana@agro.pe");
        em1.setPrincipal(true);
        maestro.getEmails().add(em1);

        Contacto secundario = new Contacto();
        secundario.setId(11L);
        secundario.setNombres("M.");
        secundario.setApellidos("Villanueva Soto");
        secundario.setTipoDoc(TipoDocumentoIdentidad.DNI);
        secundario.setNumDoc("45891234");
        secundario.setTotalComprasCant(3);
        secundario.setTotalComprasMonto(new BigDecimal("2500.00"));
        secundario.setUltimaCompraEn(ahora.minus(2, ChronoUnit.DAYS));
        ContactoEmail em2 = new ContactoEmail();
        em2.setContacto(secundario);
        em2.setEmail("mvillanueva@personal.pe");
        em2.setEmailNorm("mvillanueva@personal.pe");
        secundario.getEmails().add(em2);

        when(contactoRepository.findConDetalleById(10L)).thenReturn(Optional.of(maestro));
        when(contactoRepository.findConDetalleById(11L)).thenReturn(Optional.of(secundario));
        when(catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, 10L))
                .thenReturn(Map.of("origen_referencia", "LINKEDIN"));
        when(catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, 11L))
                .thenReturn(Map.of("presupuesto_anual", "20000"));
        when(catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.CONTACTO, 10L,
                Map.of("origen_referencia", "LINKEDIN", "presupuesto_anual", "20000")
        )).thenReturn(Map.of("origen_referencia", "LINKEDIN", "presupuesto_anual", "20000"));
        when(contactoRepository.save(maestro)).thenReturn(maestro);

        ContactoResponse fusionado = contactoService.fusionar(
                10L, new FusionRegistroRequest(11L, "Mismo DNI y cliente corporativo"), "ip-adm"
        );

        assertThat(secundario.isArchivado()).isTrue();
        assertThat(secundario.getFusionadoEn()).isEqualTo(maestro);
        assertThat(fusionado.numDoc()).isEqualTo("45891234");
        assertThat(fusionado.emails()).hasSize(2);
        assertThat(fusionado.totalComprasCant()).isEqualTo(5);
        assertThat(fusionado.totalComprasMonto()).isEqualByComparingTo("5700.00");
        assertThat(fusionado.segmentoRfm()).isEqualTo(SegmentoRfm.VIP);
        verify(actividadRepository).reasignarContacto(11L, 10L);
    }

    @Test
    void anonimizacionLey29733DebePurgarDatosPersonalesYRevocarConsentimientos() {
        autenticarComo(1L, "admin", Set.of("ADMIN"));

        Contacto contacto = new Contacto();
        contacto.setId(25L);
        contacto.setNombres("Pedro");
        contacto.setApellidos("Salinas");
        contacto.setTipoDoc(TipoDocumentoIdentidad.DNI);
        contacto.setNumDoc("10203040");
        ContactoEmail em = new ContactoEmail();
        em.setEmail("pedro@correo.pe");
        em.setEmailNorm("pedro@correo.pe");
        contacto.getEmails().add(em);

        Consentimiento previo = new Consentimiento();
        previo.setId(1L);
        previo.setContacto(contacto);
        previo.setFinalidad("COMERCIAL");
        previo.setOtorgado(true);
        previo.setCanal("WEB");

        when(contactoRepository.findConDetalleById(25L)).thenReturn(Optional.of(contacto));
        when(consentimientoRepository.findByContactoIdOrderByFechaDescIdDesc(25L)).thenReturn(List.of(previo));
        when(contactoRepository.save(contacto)).thenReturn(contacto);

        ContactoResponse anonimizado = contactoService.anonimizar(25L, "ip-ley");

        assertThat(anonimizado.anonimizado()).isTrue();
        assertThat(anonimizado.archivado()).isTrue();
        assertThat(anonimizado.nombres()).isEqualTo("ANONIMIZADO");
        assertThat(anonimizado.numDoc()).isNull();
        assertThat(anonimizado.emails()).isEmpty();
        assertThat(anonimizado.segmentoRfm()).isEqualTo(SegmentoRfm.INACTIVO);
        verify(propiedadValorRepository).eliminarPorEntidad(EntidadPersonalizable.CONTACTO, 25L);
        verify(consentimientoRepository).save(any(Consentimiento.class));
    }

    @Test
    void segmentacionRfmDebeClasificarLosCincoSegmentosAutomaticamente() {
        SegmentacionRfmService.UmbralesRfm u = new SegmentacionRfmService.UmbralesRfm(
                30, new BigDecimal("5000.00"), 3, 90, 180
        );
        Instant ahora = Instant.parse("2026-12-09T20:00:00Z");

        Contacto nuevo = new Contacto();
        nuevo.setFechaCreacion(ahora.minus(5, ChronoUnit.DAYS));
        assertThat(rfmService.calcularSegmento(nuevo, u, ahora)).isEqualTo(SegmentoRfm.NUEVO);

        Contacto vip = new Contacto();
        vip.setTotalComprasCant(4);
        vip.setTotalComprasMonto(new BigDecimal("8000.00"));
        vip.setUltimaCompraEn(ahora.minus(10, ChronoUnit.DAYS));
        assertThat(rfmService.calcularSegmento(vip, u, ahora)).isEqualTo(SegmentoRfm.VIP);

        Contacto frecuente = new Contacto();
        frecuente.setTotalComprasCant(3);
        frecuente.setTotalComprasMonto(new BigDecimal("1200.00"));
        frecuente.setUltimaCompraEn(ahora.minus(45, ChronoUnit.DAYS));
        assertThat(rfmService.calcularSegmento(frecuente, u, ahora)).isEqualTo(SegmentoRfm.FRECUENTE);

        Contacto enRiesgo = new Contacto();
        enRiesgo.setTotalComprasCant(2);
        enRiesgo.setTotalComprasMonto(new BigDecimal("900.00"));
        enRiesgo.setUltimaCompraEn(ahora.minus(120, ChronoUnit.DAYS));
        assertThat(rfmService.calcularSegmento(enRiesgo, u, ahora)).isEqualTo(SegmentoRfm.EN_RIESGO);

        Contacto inactivo = new Contacto();
        inactivo.setTotalComprasCant(2);
        inactivo.setTotalComprasMonto(new BigDecimal("900.00"));
        inactivo.setUltimaCompraEn(ahora.minus(200, ChronoUnit.DAYS));
        assertThat(rfmService.calcularSegmento(inactivo, u, ahora)).isEqualTo(SegmentoRfm.INACTIVO);
    }

    @Test
    void empresaDebeRechazarCiclosJerarquicosYSerializarFicha360SinCiclosJson() throws Exception {
        autenticarComo(1L, "admin", Set.of("ADMIN"));

        Empresa matriz = new Empresa();
        matriz.setId(1L);
        matriz.setRazonSocial("Grupo Andino Matriz S.A.C.");
        matriz.setRuc("20100100101");

        Empresa sucursal = new Empresa();
        sucursal.setId(2L);
        sucursal.setRazonSocial("Grupo Andino Sucursal Sur S.A.C.");
        sucursal.setMatriz(matriz);

        when(empresaRepository.findConDetalleById(1L)).thenReturn(Optional.of(matriz));
        when(empresaRepository.findById(2L)).thenReturn(Optional.of(sucursal));
        when(empresaRepository.existsByRucIgnoreCaseAndIdNot("20100100101", 1L)).thenReturn(false);

        EmpresaRequest intentoCiclo = new EmpresaRequest(
                "Grupo Andino Matriz S.A.C.", null, "20100100101", "Holding",
                TamanoEmpresa.CORPORATIVA, null, null, null,
                2L, // intenta asignar su propia sucursal como matriz -> ciclo 1 -> 2 -> 1
                1L, CicloVidaCrm.CLIENTE, null, List.of(), Set.of(), Map.of()
        );

        assertThatThrownBy(() -> empresaService.actualizar(1L, intentoCiclo, "ip"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ciclo jerarquico");

        // Verificacion de ausencia absoluta de ciclos JSON en grafos bidireccionales Contacto <-> Empresa <-> Matriz
        Contacto contacto = new Contacto();
        contacto.setId(5L);
        contacto.setNombres("Elena");
        contacto.setApellidos("Vargas");
        ContactoEmail email = new ContactoEmail();
        email.setId(1L);
        email.setContacto(contacto);
        email.setEmail("elena@andino.pe");
        email.setEmailNorm("elena@andino.pe");
        email.setPrincipal(true);
        contacto.getEmails().add(email);

        Direccion dir = new Direccion();
        dir.setId(1L);
        dir.setContacto(contacto);
        dir.setLinea("Av. Arequipa 1200");
        contacto.getDirecciones().add(dir);

        Etiqueta et = new Etiqueta();
        et.setId(1L);
        et.setNombre("VIP");
        contacto.getEtiquetas().add(et);

        ContactoEmpresa vinculo = new ContactoEmpresa();
        vinculo.setContacto(contacto);
        vinculo.setEmpresa(sucursal);
        vinculo.setRol("Directora Financiera");
        vinculo.setPrincipal(true);
        contacto.getEmpresas().add(vinculo);

        ContactoResponse ctoDto = crmMapper.toContactoResponse(contacto, Map.of("presupuesto_anual", "50000"));
        EmpresaResponse empDto = crmMapper.toEmpresaResponse(sucursal, Map.of("credito_aprobado", "true"));
        EmpresaResumenResponse sucResumen = crmMapper.toEmpresaResumenResponse(sucursal);

        ContactoFicha360Response fichaContacto = new ContactoFicha360Response(
                ctoDto,
                List.of(),
                new ResumenOperativo360Dto(1, new BigDecimal("1500.00"), Instant.now(), 0, BigDecimal.ZERO, 0),
                List.of()
        );
        EmpresaFicha360Response fichaEmpresa = new EmpresaFicha360Response(
                empDto,
                List.of(sucResumen),
                List.of(crmMapper.toEmpresaContactoResponse(vinculo)),
                new ResumenOperativo360Dto(1, new BigDecimal("1500.00"), Instant.now(), 0, BigDecimal.ZERO, 0),
                List.of()
        );

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String jsonContacto360 = mapper.writeValueAsString(fichaContacto);
        String jsonEmpresa360 = mapper.writeValueAsString(fichaEmpresa);

        assertThat(jsonContacto360).contains("Elena Vargas").contains("Grupo Andino Sucursal Sur S.A.C.");
        assertThat(jsonEmpresa360).contains("Grupo Andino Matriz S.A.C.").contains("Directora Financiera");
        assertThat(NormalizacionCrmUtils.escaparCeldaCsv("=CMD|' /C calc'!A0"))
                .startsWith("'=CMD");
    }

    private EntidadPersonalizable eqEntidad() {
        return org.mockito.ArgumentMatchers.eq(EntidadPersonalizable.CONTACTO);
    }

    private void autenticarComo(Long id, String username, Set<String> roles) {
        UsuarioPrincipal principal = new UsuarioPrincipal(id, username, roles, Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of())
        );
    }
}
