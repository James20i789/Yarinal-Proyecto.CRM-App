package pe.yarinal.crm.service.crm;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.CambioCicloVidaRequest;
import pe.yarinal.crm.dto.crm.request.DireccionItemRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaContactoVinculoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaFicha360Response;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResumenResponse;
import pe.yarinal.crm.dto.crm.response.ResumenOperativo360Dto;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.ContactoEmpresa;
import pe.yarinal.crm.entity.crm.Direccion;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ActividadRepository;
import pe.yarinal.crm.repository.crm.ContactoEmpresaRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.crm.PropiedadValorRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.filtro.CrmFiltroSpecifications;
import pe.yarinal.crm.service.filtro.MotorFiltroUniversal;

@Service
public class EmpresaService {

    private static final int LIMITE_EXPORTACION_CSV = 5000;

    private final EmpresaRepository empresaRepository;
    private final ContactoEmpresaRepository contactoEmpresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActividadRepository actividadRepository;
    private final PropiedadValorRepository propiedadValorRepository;
    private final CatalogoCrmService catalogoCrmService;
    private final LineaTiempoCrmService lineaTiempoService;
    private final MotorFiltroUniversal motorFiltro;
    private final CrmMapper crmMapper;
    private final AuditoriaService auditoriaService;

    public EmpresaService(
            EmpresaRepository empresaRepository,
            ContactoEmpresaRepository contactoEmpresaRepository,
            UsuarioRepository usuarioRepository,
            ActividadRepository actividadRepository,
            PropiedadValorRepository propiedadValorRepository,
            CatalogoCrmService catalogoCrmService,
            LineaTiempoCrmService lineaTiempoService,
            MotorFiltroUniversal motorFiltro,
            CrmMapper crmMapper,
            AuditoriaService auditoriaService
    ) {
        this.empresaRepository = empresaRepository;
        this.contactoEmpresaRepository = contactoEmpresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.actividadRepository = actividadRepository;
        this.propiedadValorRepository = propiedadValorRepository;
        this.catalogoCrmService = catalogoCrmService;
        this.lineaTiempoService = lineaTiempoService;
        this.motorFiltro = motorFiltro;
        this.crmMapper = crmMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmpresaResponse> buscar(FiltroRequest filtro) {
        FiltroRequest efectivo = filtro != null
                ? filtro
                : new FiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, 0, 20, null);

        Pageable pageable = PaginacionUtils.crearPageable(
                efectivo.paginaEfectiva(),
                efectivo.tamanoEfectivo(),
                efectivo.sort(),
                CrmFiltroSpecifications.CAMPOS_ORDEN_EMPRESA,
                "razonSocial",
                Sort.Direction.ASC
        );

        Map<String, PropiedadDef> propsFiltrables =
                catalogoCrmService.mapaDefinicionesFiltrables(EntidadPersonalizable.EMPRESA);
        Specification<Empresa> spec = CrmFiltroSpecifications.paraEmpresas(
                efectivo,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro,
                propsFiltrables
        );

        Page<Empresa> paginaEntidades = empresaRepository.findAll(spec, pageable);
        List<Long> ids = paginaEntidades.getContent().stream().map(Empresa::getId).toList();
        Map<Long, Map<String, String>> propsPorEmpresa =
                catalogoCrmService.cargarMapaValoresPorLote(EntidadPersonalizable.EMPRESA, ids);

        Page<EmpresaResponse> paginaDto = paginaEntidades.map(
                emp -> crmMapper.toEmpresaResponse(emp, propsPorEmpresa.getOrDefault(emp.getId(), Map.of()))
        );
        return PageResponse.from(paginaDto);
    }

    @Transactional(readOnly = true)
    public EmpresaResponse obtenerPorId(Long id) {
        Empresa empresa = obtenerEntidadVerificada(id);
        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, id);
        return crmMapper.toEmpresaResponse(empresa, props);
    }

    @Transactional(readOnly = true)
    public EmpresaFicha360Response obtenerFicha360(Long id) {
        Empresa empresa = obtenerEntidadVerificada(id);
        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, id);
        EmpresaResponse dto = crmMapper.toEmpresaResponse(empresa, props);

        List<EmpresaResumenResponse> sucursales = empresaRepository
                .findByMatrizIdAndArchivadoFalseOrderByRazonSocialAsc(id)
                .stream()
                .map(crmMapper::toEmpresaResumenResponse)
                .toList();

        List<ContactoEmpresa> vinculos = contactoEmpresaRepository
                .findConContactoByEmpresaIdOrderByPrincipalDescFechaVinculoAsc(id);

        int comprasCant = 0;
        BigDecimal comprasMonto = BigDecimal.ZERO;
        Instant ultimaCompra = null;
        List<EmpresaContactoVinculoResponse> contactosDto = new ArrayList<>();

        for (ContactoEmpresa v : vinculos) {
            Contacto c = v.getContacto();
            if (c.isAnonimizado() || c.getFusionadoEn() != null) {
                continue;
            }
            contactosDto.add(crmMapper.toEmpresaContactoResponse(v));
            comprasCant += c.getTotalComprasCant();
            if (c.getTotalComprasMonto() != null) {
                comprasMonto = comprasMonto.add(c.getTotalComprasMonto());
            }
            if (c.getUltimaCompraEn() != null
                    && (ultimaCompra == null || c.getUltimaCompraEn().isAfter(ultimaCompra))) {
                ultimaCompra = c.getUltimaCompraEn();
            }
        }

        List<ActividadTimelineResponse> timeline = actividadRepository
                .findByEmpresaIdOrderByFechaEventoDescIdDesc(id, PageRequest.of(0, 20))
                .map(crmMapper::toActividadResponse)
                .getContent();

        ResumenOperativo360Dto resumen = new ResumenOperativo360Dto(
                comprasCant, comprasMonto, ultimaCompra, 0, BigDecimal.ZERO, 0
        );

        return new EmpresaFicha360Response(dto, sucursales, contactosDto, resumen, timeline);
    }

    @Transactional
    public EmpresaResponse crear(EmpresaRequest request, String ipHash) {
        String ruc = NormalizacionCrmUtils.limpiarOpcional(request.ruc());
        if (ruc != null && empresaRepository.existsByRucIgnoreCase(ruc)) {
            throw new ConflictoNegocioException("Ya existe una empresa registrada con el RUC '" + ruc + "'.");
        }

        Empresa empresa = new Empresa();
        aplicarDatosBasicos(empresa, request, ruc, null);
        empresa.setUltimaActividadEn(Instant.now());

        Empresa guardada = empresaRepository.save(empresa);
        Map<String, String> props = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.EMPRESA,
                guardada.getId(),
                request.propiedadesPersonalizadas()
        );

        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.EMPRESA,
                guardada.getId(),
                null,
                guardada.getId(),
                "Empresa registrada en CRM",
                null,
                Map.of("cicloVida", guardada.getCicloVida().name())
        );

        auditoriaService.registrar(
                "EMPRESA",
                guardada.getId(),
                "CREAR",
                ipHash,
                Map.of("cicloVida", guardada.getCicloVida().name())
        );
        return crmMapper.toEmpresaResponse(guardada, props);
    }

    @Transactional
    public EmpresaResponse actualizar(Long id, EmpresaRequest request, String ipHash) {
        Empresa empresa = obtenerEntidadVerificada(id);
        if (empresa.getFusionadaEn() != null) {
            throw new ConflictoNegocioException("No se puede modificar una empresa absorbida en una fusion.");
        }

        String ruc = NormalizacionCrmUtils.limpiarOpcional(request.ruc());
        if (ruc != null && empresaRepository.existsByRucIgnoreCaseAndIdNot(ruc, id)) {
            throw new ConflictoNegocioException("Ya existe otra empresa registrada con el RUC '" + ruc + "'.");
        }

        CicloVidaCrm cicloAnterior = empresa.getCicloVida();
        aplicarDatosBasicos(empresa, request, ruc, id);
        Empresa guardada = empresaRepository.save(empresa);

        Map<String, String> props = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.EMPRESA,
                guardada.getId(),
                request.propiedadesPersonalizadas()
        );

        if (cicloAnterior != guardada.getCicloVida()) {
            lineaTiempoService.registrarEvento(
                    TipoActividad.CAMBIO_ETAPA,
                    EntidadActividad.EMPRESA,
                    guardada.getId(),
                    null,
                    guardada.getId(),
                    "Cambio de ciclo de vida: " + cicloAnterior + " -> " + guardada.getCicloVida(),
                    null,
                    Map.of("anterior", cicloAnterior.name(), "nuevo", guardada.getCicloVida().name())
            );
        }

        auditoriaService.registrar(
                "EMPRESA",
                guardada.getId(),
                "EDITAR",
                ipHash,
                Map.of("cicloVida", guardada.getCicloVida().name(), "archivado", guardada.isArchivado())
        );
        return crmMapper.toEmpresaResponse(guardada, props);
    }

    @Transactional
    public EmpresaResponse cambiarCicloVida(Long id, CambioCicloVidaRequest request, String ipHash) {
        Empresa empresa = obtenerEntidadVerificada(id);
        CicloVidaCrm anterior = empresa.getCicloVida();
        empresa.setCicloVida(request.cicloVida());
        Empresa guardada = empresaRepository.save(empresa);

        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ETAPA,
                EntidadActividad.EMPRESA,
                id,
                null,
                id,
                "Ciclo de vida actualizado a " + request.cicloVida(),
                request.motivo(),
                Map.of("anterior", anterior.name(), "nuevo", request.cicloVida().name())
        );
        auditoriaService.registrar(
                "EMPRESA", id, "CAMBIAR_CICLO_VIDA", ipHash, Map.of("nuevo", request.cicloVida().name())
        );

        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, id);
        return crmMapper.toEmpresaResponse(guardada, props);
    }

    @Transactional
    public EmpresaResponse cambiarArchivado(Long id, boolean archivar, String ipHash) {
        Empresa empresa = obtenerEntidadVerificada(id);
        empresa.setArchivado(archivar);
        Empresa guardada = empresaRepository.save(empresa);

        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.EMPRESA,
                id,
                null,
                id,
                archivar ? "Empresa archivada" : "Empresa restaurada",
                null,
                Map.of("archivado", archivar)
        );
        auditoriaService.registrar(
                "EMPRESA", id, archivar ? "ARCHIVAR" : "RESTAURAR", ipHash, Map.of("archivado", archivar)
        );

        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, id);
        return crmMapper.toEmpresaResponse(guardada, props);
    }

    @Transactional(readOnly = true)
    public List<DuplicadoCandidatoResponse> detectarDuplicados(
            String ruc,
            String razonSocial,
            Long excluirId
    ) {
        String rucLimpio = NormalizacionCrmUtils.limpiarOpcional(ruc);
        String razonLimpia = NormalizacionCrmUtils.limpiarOpcional(razonSocial);
        if (rucLimpio == null && razonLimpia == null) {
            return List.of();
        }

        List<Empresa> candidatos = empresaRepository.buscarPosiblesDuplicados(rucLimpio, razonLimpia, excluirId);
        List<DuplicadoCandidatoResponse> salida = new ArrayList<>();

        for (Empresa c : candidatos) {
            List<String> motivos = new ArrayList<>();
            if (rucLimpio != null && c.getRuc() != null && c.getRuc().equalsIgnoreCase(rucLimpio)) {
                motivos.add("RUC");
            }
            if (razonLimpia != null && c.getRazonSocial().toLowerCase().contains(razonLimpia.toLowerCase())) {
                motivos.add("RAZON_SOCIAL");
            }
            salida.add(new DuplicadoCandidatoResponse(
                    c.getId(),
                    c.getRazonSocial(),
                    c.getRuc() != null ? "RUC " + c.getRuc() : "Sin RUC",
                    motivos
            ));
        }
        return salida;
    }

    @Transactional
    public EmpresaResponse fusionar(Long maestraId, FusionRegistroRequest request, String ipHash) {
        if (maestraId.equals(request.secundarioId())) {
            throw new SolicitudInvalidaException("No se puede fusionar una empresa consigo misma.");
        }

        Empresa maestra = obtenerEntidadVerificada(maestraId);
        Empresa secundaria = obtenerEntidadVerificada(request.secundarioId());

        if (maestra.getFusionadaEn() != null || secundaria.getFusionadaEn() != null) {
            throw new ConflictoNegocioException("Una de las empresas seleccionadas ya fue fusionada previamente.");
        }

        // Transferir RUC si la maestra carecia de el
        String rucHeredable = (maestra.getRuc() == null && secundaria.getRuc() != null)
                ? secundaria.getRuc()
                : null;
        if (rucHeredable != null) {
            secundaria.setRuc(null);
            empresaRepository.saveAndFlush(secundaria);
            maestra.setRuc(rucHeredable);
        }
        if (maestra.getRubro() == null && secundaria.getRubro() != null) {
            maestra.setRubro(secundaria.getRubro());
        }
        if (maestra.getSitioWeb() == null && secundaria.getSitioWeb() != null) {
            maestra.setSitioWeb(secundaria.getSitioWeb());
        }
        if (maestra.getTelefono() == null && secundaria.getTelefono() != null) {
            maestra.setTelefono(secundaria.getTelefono());
        }
        if (maestra.getEmail() == null && secundaria.getEmail() != null) {
            maestra.setEmail(secundaria.getEmail());
        }

        // Evitar que la maestra apunte como matriz a la secundaria absorbida
        if (maestra.getMatriz() != null && maestra.getMatriz().getId().equals(secundaria.getId())) {
            maestra.setMatriz(secundaria.getMatriz());
        }

        maestra.getEtiquetas().addAll(secundaria.getEtiquetas());

        for (Direccion dir : new ArrayList<>(secundaria.getDirecciones())) {
            Direccion copia = new Direccion();
            copia.setEmpresa(maestra);
            copia.setTipo(dir.getTipo());
            copia.setLinea(dir.getLinea());
            copia.setCiudad(dir.getCiudad());
            copia.setRegion(dir.getRegion());
            copia.setPais(dir.getPais());
            copia.setCodigoPostal(dir.getCodigoPostal());
            copia.setPrincipal(false);
            maestra.getDirecciones().add(copia);
        }

        // Reasignar vinculos Contacto x Empresa sin duplicar pares existentes
        Set<Long> contactosYaEnMaestra = new HashSet<>();
        for (ContactoEmpresa vm : contactoEmpresaRepository
                .findConContactoByEmpresaIdOrderByPrincipalDescFechaVinculoAsc(maestraId)) {
            contactosYaEnMaestra.add(vm.getContacto().getId());
        }
        for (ContactoEmpresa vs : contactoEmpresaRepository
                .findConContactoByEmpresaIdOrderByPrincipalDescFechaVinculoAsc(secundaria.getId())) {
            Long cId = vs.getContacto().getId();
            if (!contactosYaEnMaestra.contains(cId)) {
                ContactoEmpresa nuevoVinculo = new ContactoEmpresa();
                nuevoVinculo.setContacto(vs.getContacto());
                nuevoVinculo.setEmpresa(maestra);
                nuevoVinculo.setRol(vs.getRol());
                nuevoVinculo.setPrincipal(vs.isPrincipal());
                nuevoVinculo.setFechaVinculo(vs.getFechaVinculo());
                contactoEmpresaRepository.save(nuevoVinculo);
            }
            contactoEmpresaRepository.delete(vs);
        }

        // Fusionar propiedades personalizadas conservando las ya presentes en maestra
        Map<String, String> propsMaestra = new LinkedHashMap<>(
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, maestraId)
        );
        Map<String, String> propsSecundaria =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.EMPRESA, secundaria.getId());
        for (Map.Entry<String, String> entry : propsSecundaria.entrySet()) {
            propsMaestra.putIfAbsent(entry.getKey(), entry.getValue());
        }
        propiedadValorRepository.eliminarPorEntidad(EntidadPersonalizable.EMPRESA, secundaria.getId());
        Map<String, String> propsFinales = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.EMPRESA, maestraId, propsMaestra
        );

        empresaRepository.reasignarSucursales(secundaria.getId(), maestraId);
        actividadRepository.reasignarEmpresa(secundaria.getId(), maestraId);

        secundaria.setFusionadaEn(maestra);
        secundaria.setArchivado(true);
        empresaRepository.save(secundaria);
        Empresa guardada = empresaRepository.save(maestra);

        lineaTiempoService.registrarEvento(
                TipoActividad.FUSION,
                EntidadActividad.EMPRESA,
                maestraId,
                null,
                maestraId,
                "Fusion de empresa #" + secundaria.getId() + " en #" + maestraId,
                request.motivo(),
                Map.of("empresaAbsorbidaId", secundaria.getId())
        );
        auditoriaService.registrar(
                "EMPRESA",
                maestraId,
                "FUSIONAR",
                ipHash,
                Map.of("secundariaId", secundaria.getId())
        );

        return crmMapper.toEmpresaResponse(guardada, propsFinales);
    }

    @Transactional(readOnly = true)
    public String exportarCsv(FiltroRequest filtro) {
        Map<String, PropiedadDef> propsFiltrables =
                catalogoCrmService.mapaDefinicionesFiltrables(EntidadPersonalizable.EMPRESA);
        Specification<Empresa> spec = CrmFiltroSpecifications.paraEmpresas(
                filtro,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro,
                propsFiltrables
        );

        Pageable pageable = PageRequest.of(0, LIMITE_EXPORTACION_CSV, Sort.by(Sort.Direction.ASC, "id"));
        List<Empresa> lista = empresaRepository.findAll(spec, pageable).getContent();

        StringBuilder sb = new StringBuilder();
        sb.append("id,razon_social,ruc,rubro,tamano,ciclo_vida,email,telefono,archivado\n");
        for (Empresa e : lista) {
            sb.append(NormalizacionCrmUtils.escaparCeldaCsv(e.getId())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getRazonSocial())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getRuc())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getRubro())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getTamano())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getCicloVida())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getEmail())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(e.getTelefono())).append(',')
                    .append(e.isArchivado())
                    .append('\n');
        }
        return sb.toString();
    }

    private Empresa obtenerEntidadVerificada(Long id) {
        Empresa empresa = empresaRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                empresa.getPropietario() != null ? empresa.getPropietario().getId() : null
        );
        return empresa;
    }

    private void aplicarDatosBasicos(Empresa empresa, EmpresaRequest request, String ruc, Long idActual) {
        empresa.setRazonSocial(request.razonSocial().trim());
        empresa.setNombreComercial(NormalizacionCrmUtils.limpiarOpcional(request.nombreComercial()));
        empresa.setRuc(ruc);
        empresa.setRubro(NormalizacionCrmUtils.limpiarOpcional(request.rubro()));
        empresa.setTamano(request.tamano());
        empresa.setSitioWeb(NormalizacionCrmUtils.limpiarOpcional(request.sitioWeb()));
        empresa.setTelefono(NormalizacionCrmUtils.limpiarOpcional(request.telefono()));
        String email = NormalizacionCrmUtils.limpiarOpcional(request.email());
        empresa.setEmail(email != null ? NormalizacionCrmUtils.normalizarEmail(email) : null);
        empresa.setCicloVida(request.cicloVida() != null ? request.cicloVida() : CicloVidaCrm.LEAD);
        empresa.setNotas(NormalizacionCrmUtils.limpiarOpcional(request.notas()));

        if (request.matrizId() != null) {
            if (idActual != null && idActual.equals(request.matrizId())) {
                throw new ReglaNegocioException("Una empresa no puede ser su propia empresa matriz.");
            }
            Empresa matriz = empresaRepository.findById(request.matrizId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe la empresa matriz con id " + request.matrizId() + "."
                    ));
            if (idActual != null) {
                validarSinCicloJerarquico(idActual, matriz);
            }
            empresa.setMatriz(matriz);
        } else {
            empresa.setMatriz(null);
        }

        empresa.setPropietario(resolverPropietario(request.propietarioId()));
        empresa.setEtiquetas(catalogoCrmService.resolverEtiquetas(request.etiquetaIds()));

        empresa.getDirecciones().clear();
        if (request.direcciones() != null) {
            for (DireccionItemRequest d : request.direcciones()) {
                Direccion dir = new Direccion();
                dir.setEmpresa(empresa);
                dir.setTipo(d.tipo() != null && !d.tipo().isBlank() ? d.tipo().trim().toUpperCase() : "PRINCIPAL");
                dir.setLinea(d.linea().trim());
                dir.setCiudad(NormalizacionCrmUtils.limpiarOpcional(d.ciudad()));
                dir.setRegion(NormalizacionCrmUtils.limpiarOpcional(d.region()));
                dir.setPais(d.pais() != null && !d.pais().isBlank() ? d.pais().trim() : "Peru");
                dir.setCodigoPostal(NormalizacionCrmUtils.limpiarOpcional(d.codigoPostal()));
                dir.setPrincipal(d.principal());
                empresa.getDirecciones().add(dir);
            }
        }
    }

    private void validarSinCicloJerarquico(Long empresaId, Empresa candidataMatriz) {
        Set<Long> visitados = new HashSet<>();
        visitados.add(empresaId);
        Empresa cursor = candidataMatriz;
        while (cursor != null) {
            if (!visitados.add(cursor.getId())) {
                throw new ReglaNegocioException(
                        "La asignacion de matriz seleccionada genera un ciclo jerarquico invalido."
                );
            }
            cursor = cursor.getMatriz();
        }
    }

    private Usuario resolverPropietario(Long propietarioSolicitadoId) {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        Long efectivoId = restringido != null
                ? restringido
                : (propietarioSolicitadoId != null
                        ? propietarioSolicitadoId
                        : SecurityUtils.obtenerUsuarioIdActual().orElse(null));
        if (efectivoId == null) {
            return null;
        }
        return usuarioRepository.findById(efectivoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el usuario propietario con id " + efectivoId + "."
                ));
    }
}
