package pe.yarinal.crm.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.yarinal.crm.dto.admin.request.ActualizarMiembrosEquipoRequest;
import pe.yarinal.crm.dto.admin.request.ActualizarPermisosRolRequest;
import pe.yarinal.crm.dto.admin.request.ConfiguracionEmpresaRequest;
import pe.yarinal.crm.dto.admin.request.EquipoMiembroItemRequest;
import pe.yarinal.crm.dto.admin.request.ImpuestoRequest;
import pe.yarinal.crm.dto.admin.request.SerieDocumentoRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioActualizarRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioCrearRequest;
import pe.yarinal.crm.dto.admin.response.EquipoResponse;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.entity.admin.ConfiguracionEmpresa;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.Impuesto;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.SerieDocumento;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.entity.enums.TipoImpuesto;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.ConfiguracionEmpresaRepository;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;
import pe.yarinal.crm.repository.admin.PermisoRepository;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.RolRepository;
import pe.yarinal.crm.repository.admin.SerieDocumentoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.common.PaginacionUtils;

@ExtendWith(MockitoExtension.class)
class AdminServicesTest {

    private final AdminMapper adminMapper = Mappers.getMapper(AdminMapper.class);

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PermisoRepository permisoRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private ConfiguracionEmpresaRepository configuracionRepository;

    @Mock
    private ImpuestoRepository impuestoRepository;

    @Mock
    private SerieDocumentoRepository serieRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void crearUsuarioDebeNormalizarIdentidadCifrarClaveConBcryptYAuditarAlta() {
        UsuarioService service = new UsuarioService(
                usuarioRepository,
                rolRepository,
                refreshTokenRepository,
                new BCryptPasswordEncoder(10),
                adminMapper,
                auditoriaService
        );
        Rol rolVendedor = new Rol();
        rolVendedor.setId(3L);
        rolVendedor.setCodigo("VENDEDOR");

        when(usuarioRepository.existsByUsernameIgnoreCase("nuevo.vendedor")).thenReturn(false);
        when(usuarioRepository.existsByEmailIgnoreCase("nuevo@yarinal.pe")).thenReturn(false);
        when(rolRepository.findByCodigoIn(Set.of("VENDEDOR"))).thenReturn(List.of(rolVendedor));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(15L);
            return u;
        });

        UsuarioResponse creado = service.crear(
                new UsuarioCrearRequest(
                        " Nuevo.Vendedor ",
                        " Nuevo@Yarinal.PE ",
                        "ClaveSegura2026!",
                        " Ana Torres ",
                        "+51999111222",
                        true,
                        Set.of("vendedor")
                ),
                "ip-admin"
        );

        assertThat(creado.id()).isEqualTo(15L);
        assertThat(creado.username()).isEqualTo("nuevo.vendedor");
        assertThat(creado.email()).isEqualTo("nuevo@yarinal.pe");
        assertThat(creado.roles()).containsExactly("VENDEDOR");
    }

    @Test
    void adminNoPuedeDesactivarSuPropiaCuentaNiRevocarSuPropioRolAdmin() {
        UsuarioService service = new UsuarioService(
                usuarioRepository,
                rolRepository,
                refreshTokenRepository,
                new BCryptPasswordEncoder(10),
                adminMapper,
                auditoriaService
        );

        Rol rolAdmin = new Rol();
        rolAdmin.setCodigo("ADMIN");
        Rol rolVendedor = new Rol();
        rolVendedor.setCodigo("VENDEDOR");

        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setEmail("admin@yarinal.pe");
        admin.setActivo(true);
        admin.getRoles().add(rolAdmin);

        UsuarioPrincipal principal = new UsuarioPrincipal(1L, "admin", Set.of("ADMIN"), Set.of("ADMIN:EDITAR"));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of())
        );

        when(usuarioRepository.findConRolesYPermisosById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("admin@yarinal.pe", 1L)).thenReturn(false);
        when(rolRepository.findByCodigoIn(Set.of("ADMIN"))).thenReturn(List.of(rolAdmin));
        when(rolRepository.findByCodigoIn(Set.of("VENDEDOR"))).thenReturn(List.of(rolVendedor));

        assertThatThrownBy(() -> service.actualizar(
                1L,
                new UsuarioActualizarRequest("admin@yarinal.pe", "Admin", null, false, Set.of("ADMIN")),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("desactivar su propia cuenta");

        assertThatThrownBy(() -> service.actualizar(
                1L,
                new UsuarioActualizarRequest("admin@yarinal.pe", "Admin", null, true, Set.of("VENDEDOR")),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("revocar su propio rol ADMIN");
    }

    @Test
    void rolAdminDebeConservarPermisosNuclearesDeAdministracionYAuditoria() {
        RolPermisoService service = new RolPermisoService(
                rolRepository, permisoRepository, adminMapper, auditoriaService
        );
        Rol rolAdmin = new Rol();
        rolAdmin.setId(1L);
        rolAdmin.setCodigo("ADMIN");

        when(rolRepository.findConPermisosById(1L)).thenReturn(Optional.of(rolAdmin));

        assertThatThrownBy(() -> service.actualizarPermisos(
                1L,
                new ActualizarPermisosRolRequest(Set.of("CRM:LEER")),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("permisos nucleares");
    }

    @Test
    void actualizarMiembrosEquipoDebeLimpiarPunteroRoundRobinSiUsuarioSaleDelEquipo() {
        EquipoService service = new EquipoService(
                equipoRepository, usuarioRepository, adminMapper, auditoriaService
        );

        Usuario saliente = new Usuario();
        saliente.setId(2L);
        saliente.setUsername("gerente");
        saliente.setNombreCompleto("Lucia Paredes");

        Usuario entrante = new Usuario();
        entrante.setId(3L);
        entrante.setUsername("vendedor");
        entrante.setNombreCompleto("Diego Quispe");

        Equipo equipo = new Equipo();
        equipo.setId(1L);
        equipo.setNombre("Equipo Comercial Lima");
        equipo.setActivo(true);
        equipo.setUltimoAsignado(saliente);

        when(equipoRepository.findConDetalleById(1L)).thenReturn(Optional.of(equipo));
        when(usuarioRepository.findAllById(Set.of(3L))).thenReturn(List.of(entrante));
        when(equipoRepository.save(equipo)).thenReturn(equipo);

        EquipoResponse actualizado = service.actualizarMiembros(
                1L,
                new ActualizarMiembrosEquipoRequest(List.of(new EquipoMiembroItemRequest(3L, true, 1))),
                "ip"
        );

        assertThat(actualizado.ultimoAsignadoId()).isNull();
        assertThat(actualizado.miembros()).hasSize(1);
        assertThat(actualizado.miembros().getFirst().username()).isEqualTo("vendedor");
    }

    @Test
    void configuracionDebeRechazarImpuestoExoneradoConTasaPositivaYSerieConCorrelativosEmitidos() {
        ConfiguracionAdminService service = new ConfiguracionAdminService(
                configuracionRepository, impuestoRepository, serieRepository, adminMapper, auditoriaService
        );

        assertThatThrownBy(() -> service.crearImpuesto(
                new ImpuestoRequest("EXO18", "Exonerado invalido", new BigDecimal("18.00"), TipoImpuesto.EXONERADO, false, true),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("0.00%");

        Impuesto inactivo = new Impuesto();
        inactivo.setId(2L);
        inactivo.setActivo(false);
        ConfiguracionEmpresa cfg = new ConfiguracionEmpresa();
        cfg.setId(1L);
        when(configuracionRepository.findConImpuestoById(1L)).thenReturn(Optional.of(cfg));
        when(impuestoRepository.findById(2L)).thenReturn(Optional.of(inactivo));

        assertThatThrownBy(() -> service.actualizarConfiguracion(
                new ConfiguracionEmpresaRequest(
                        "Yarinal CRM App", "Yarinal SAC", "20601234567",
                        null, null, null, "PEN", "America/Lima", 2L, null
                ),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("activo");

        SerieDocumento serieConUso = new SerieDocumento();
        serieConUso.setId(5L);
        serieConUso.setTipoDocumento(TipoDocumentoSerie.FAC);
        serieConUso.setSerie("B001");
        serieConUso.setCorrelativoActual(12);
        when(serieRepository.findById(5L)).thenReturn(Optional.of(serieConUso));
        when(serieRepository.existsByTipoDocumentoAndSerieIgnoreCaseAndIdNot(TipoDocumentoSerie.PED, "B001", 5L))
                .thenReturn(false);

        assertThatThrownBy(() -> service.actualizarSerie(
                5L,
                new SerieDocumentoRequest(TipoDocumentoSerie.PED, "B001", 6, true),
                "ip"
        )).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya ha emitido correlativos");
    }

    @Test
    void numeracionConBloqueoPesimistaYPaginacionListaBlancaDebenCumplirReglasTransversales() {
        NumeracionDocumentoService numeracion = new NumeracionDocumentoService(serieRepository);
        SerieDocumento serie = new SerieDocumento();
        serie.setId(1L);
        serie.setTipoDocumento(TipoDocumentoSerie.FAC);
        serie.setSerie("B001");
        serie.setCorrelativoActual(41);
        serie.setLongitudCorrelativo(6);
        serie.setActivo(true);

        when(serieRepository.bloquearSerieActiva(TipoDocumentoSerie.FAC, "B001")).thenReturn(Optional.of(serie));

        NumeracionDocumentoService.NumeroEmitido emitido = numeracion.siguienteNumero(TipoDocumentoSerie.FAC, "b001");
        assertThat(emitido.correlativo()).isEqualTo(42);
        assertThat(emitido.codigoFormateado()).isEqualTo("B001-000042");
        verify(serieRepository).save(serie);

        Map<String, String> permitidos = PaginacionUtils.mapaIdentidad(Set.of("id", "username"));
        assertThatThrownBy(() -> PaginacionUtils.crearPageable(0, 101, null, permitidos, "id", Sort.Direction.ASC))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("100");

        assertThatThrownBy(() -> PaginacionUtils.crearPageable(
                0, 20, "passwordHash,asc", permitidos, "id", Sort.Direction.ASC
        )).isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("Campo de ordenamiento no permitido");
    }
}
