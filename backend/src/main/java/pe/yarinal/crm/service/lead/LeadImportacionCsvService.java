package pe.yarinal.crm.service.lead;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.lead.request.ImportacionCsvLeadRequest;
import pe.yarinal.crm.dto.lead.request.LeadRequest;
import pe.yarinal.crm.dto.lead.response.FilaImportacionLeadDto;
import pe.yarinal.crm.dto.lead.response.ImportacionCsvLeadResponse;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

/**
 * Importador CSV de leads con mapeo de columnas configurable, vista previa sin escritura
 * y reporte fila por fila de registros validos/creados, duplicados y errores.
 */
@Service
public class LeadImportacionCsvService {

    private static final int MAX_FILAS_LOTE = 500;
    private static final Pattern PATRON_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final LeadService leadService;
    private final LeadProspectoRepository leadRepository;
    private final ContactoRepository contactoRepository;
    private final AuditoriaService auditoriaService;

    public LeadImportacionCsvService(
            LeadService leadService,
            LeadProspectoRepository leadRepository,
            ContactoRepository contactoRepository,
            AuditoriaService auditoriaService
    ) {
        this.leadService = leadService;
        this.leadRepository = leadRepository;
        this.contactoRepository = contactoRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public ImportacionCsvLeadResponse vistaPrevia(ImportacionCsvLeadRequest request) {
        return procesar(request, true, null);
    }

    @Transactional
    public ImportacionCsvLeadResponse ejecutarImportacion(ImportacionCsvLeadRequest request, String ipHash) {
        ImportacionCsvLeadResponse res = procesar(request, false, ipHash);
        auditoriaService.registrar(
                "LEAD",
                null,
                "IMPORTAR_CSV",
                ipHash,
                Map.of(
                        "totalFilas", res.totalFilas(),
                        "creados", res.validasOCreadas(),
                        "duplicados", res.duplicados(),
                        "errores", res.errores()
                )
        );
        return res;
    }

    private ImportacionCsvLeadResponse procesar(
            ImportacionCsvLeadRequest request,
            boolean soloVistaPrevia,
            String ipHash
    ) {
        List<String> lineas = request.contenidoCsv()
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .lines()
                .filter(l -> !l.isBlank())
                .toList();

        if (lineas.size() < 2) {
            throw new SolicitudInvalidaException(
                    "El archivo CSV debe contener al menos una fila de cabeceras y una fila de datos."
            );
        }
        if (lineas.size() - 1 > MAX_FILAS_LOTE) {
            throw new SolicitudInvalidaException(
                    "El lote CSV excede el maximo permitido de " + MAX_FILAS_LOTE + " filas."
            );
        }

        char delimitador = resolverDelimitador(request.delimitador(), lineas.getFirst());
        List<String> cabeceras = parsearLineaCsv(lineas.getFirst(), delimitador);
        Map<String, Integer> indicePorCampo = construirMapaIndices(cabeceras, request.mapeoColumnas());

        Set<String> emailsEnLote = new HashSet<>();
        Set<String> telefonosEnLote = new HashSet<>();
        List<FilaImportacionLeadDto> filasReporte = new ArrayList<>();
        int validasOCreadas = 0;
        int duplicados = 0;
        int errores = 0;

        FuenteLead fuenteDefecto = request.fuentePorDefecto() != null
                ? request.fuentePorDefecto()
                : FuenteLead.IMPORTACION;

        for (int i = 1; i < lineas.size(); i++) {
            int numeroFila = i + 1;
            List<String> cols = parsearLineaCsv(lineas.get(i), delimitador);

            String nombres = extraer(cols, indicePorCampo, "nombres");
            String apellidos = extraer(cols, indicePorCampo, "apellidos");
            String email = extraer(cols, indicePorCampo, "email");
            String telefono = extraer(cols, indicePorCampo, "telefono");
            String empresa = extraer(cols, indicePorCampo, "empresaNombre");
            String empresaRuc = extraer(cols, indicePorCampo, "empresaRuc");
            String cargo = extraer(cols, indicePorCampo, "cargo");
            String fuenteCruda = extraer(cols, indicePorCampo, "fuente");
            String utmSource = extraer(cols, indicePorCampo, "utmSource");
            String utmMedium = extraer(cols, indicePorCampo, "utmMedium");
            String utmCampaign = extraer(cols, indicePorCampo, "utmCampaign");
            String notas = extraer(cols, indicePorCampo, "notas");

            List<String> fallosFila = new ArrayList<>();
            if (nombres == null) {
                fallosFila.add("nombres obligatorio");
            }
            if (apellidos == null) {
                fallosFila.add("apellidos obligatorio");
            }
            if (email == null && telefono == null) {
                fallosFila.add("requiere email o telefono");
            }
            if (email != null && !PATRON_EMAIL.matcher(email).matches()) {
                fallosFila.add("email invalido");
            }
            if (empresaRuc != null && (empresaRuc.length() < 8 || empresaRuc.length() > 20)) {
                fallosFila.add("empresaRuc debe tener entre 8 y 20 caracteres");
            }

            FuenteLead fuenteFila = fuenteDefecto;
            if (fuenteCruda != null) {
                try {
                    fuenteFila = FuenteLead.valueOf(fuenteCruda.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    fallosFila.add("fuente invalida: " + fuenteCruda);
                }
            }

            if (!fallosFila.isEmpty()) {
                errores++;
                filasReporte.add(new FilaImportacionLeadDto(
                        numeroFila, "ERROR", nombres, apellidos, email, telefono, null, String.join("; ", fallosFila)
                ));
                continue;
            }

            String emailNorm = email != null ? NormalizacionCrmUtils.normalizarEmail(email) : null;
            String telNorm = telefono != null ? NormalizacionCrmUtils.normalizarTelefono(telefono) : null;

            String motivoDup = detectarDuplicadoFila(emailNorm, telNorm, emailsEnLote, telefonosEnLote);
            if (motivoDup != null) {
                duplicados++;
                filasReporte.add(new FilaImportacionLeadDto(
                        numeroFila, "DUPLICADO", nombres, apellidos, email, telefono, null, motivoDup
                ));
                continue;
            }

            if (emailNorm != null) {
                emailsEnLote.add(emailNorm);
            }
            if (telNorm != null) {
                telefonosEnLote.add(telNorm);
            }

            if (soloVistaPrevia) {
                validasOCreadas++;
                filasReporte.add(new FilaImportacionLeadDto(
                        numeroFila, "VALIDA", nombres, apellidos, email, telefono, null, "Lista para importar"
                ));
            } else {
                LeadRequest alta = new LeadRequest(
                        nombres,
                        apellidos,
                        email,
                        telefono,
                        empresa,
                        empresaRuc,
                        cargo,
                        fuenteFila,
                        utmSource,
                        utmMedium,
                        utmCampaign,
                        null,
                        request.equipoId(),
                        request.asignarRoundRobin(),
                        notas
                );
                LeadResponse creado = leadService.crear(alta, ipHash);
                validasOCreadas++;
                filasReporte.add(new FilaImportacionLeadDto(
                        numeroFila, "CREADA", nombres, apellidos, email, telefono, creado.id(), "Lead creado #" + creado.id()
                ));
            }
        }

        return new ImportacionCsvLeadResponse(
                soloVistaPrevia,
                cabeceras,
                lineas.size() - 1,
                validasOCreadas,
                duplicados,
                errores,
                filasReporte
        );
    }

    private String detectarDuplicadoFila(
            String emailNorm,
            String telNorm,
            Set<String> emailsEnLote,
            Set<String> telefonosEnLote
    ) {
        if (emailNorm != null && emailsEnLote.contains(emailNorm)) {
            return "Email repetido dentro del mismo archivo CSV";
        }
        if (telNorm != null && telefonosEnLote.contains(telNorm)) {
            return "Telefono repetido dentro del mismo archivo CSV";
        }
        if (!leadRepository.buscarPosiblesDuplicados(emailNorm, telNorm, null).isEmpty()) {
            return "Ya existe un lead activo con el mismo email o telefono";
        }
        boolean existeContacto = !contactoRepository.buscarPosiblesDuplicados(
                emailNorm != null,
                emailNorm != null ? List.of(emailNorm) : List.of("__ninguno__"),
                telNorm != null,
                telNorm != null ? List.of(telNorm) : List.of("__ninguno__"),
                null,
                null,
                null
        ).isEmpty();
        if (existeContacto) {
            return "Ya existe un contacto registrado en CRM con el mismo email o telefono";
        }
        return null;
    }

    private Map<String, Integer> construirMapaIndices(List<String> cabeceras, Map<String, String> mapeoExplicito) {
        Map<String, Integer> indicePorCabeceraNorm = new HashMap<>();
        for (int i = 0; i < cabeceras.size(); i++) {
            indicePorCabeceraNorm.put(normalizarCabecera(cabeceras.get(i)), i);
        }

        Map<String, Integer> resultado = new HashMap<>();
        if (mapeoExplicito != null && !mapeoExplicito.isEmpty()) {
            for (Map.Entry<String, String> entry : mapeoExplicito.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isBlank()) {
                    Integer idx = indicePorCabeceraNorm.get(normalizarCabecera(entry.getValue()));
                    if (idx != null) {
                        resultado.put(entry.getKey().trim(), idx);
                    }
                }
            }
        }

        // Autodeteccion de cabeceras estandar para campos no mapeados manualmente
        asignarSiAusente(resultado, "nombres", indicePorCabeceraNorm, "nombres", "nombre", "first_name");
        asignarSiAusente(resultado, "apellidos", indicePorCabeceraNorm, "apellidos", "apellido", "last_name");
        asignarSiAusente(resultado, "email", indicePorCabeceraNorm, "email", "correo", "correo_electronico");
        asignarSiAusente(resultado, "telefono", indicePorCabeceraNorm, "telefono", "celular", "movil", "phone");
        asignarSiAusente(resultado, "empresaNombre", indicePorCabeceraNorm, "empresa", "empresa_nombre", "razon_social", "company");
        asignarSiAusente(resultado, "empresaRuc", indicePorCabeceraNorm, "empresa_ruc", "ruc");
        asignarSiAusente(resultado, "cargo", indicePorCabeceraNorm, "cargo", "puesto", "job_title");
        asignarSiAusente(resultado, "fuente", indicePorCabeceraNorm, "fuente", "origen", "source");
        asignarSiAusente(resultado, "utmSource", indicePorCabeceraNorm, "utm_source", "utmsource");
        asignarSiAusente(resultado, "utmMedium", indicePorCabeceraNorm, "utm_medium", "utmmedium");
        asignarSiAusente(resultado, "utmCampaign", indicePorCabeceraNorm, "utm_campaign", "utmcampaign");
        asignarSiAusente(resultado, "notas", indicePorCabeceraNorm, "notas", "comentarios", "notes");

        return resultado;
    }

    private void asignarSiAusente(
            Map<String, Integer> destino,
            String campo,
            Map<String, Integer> cabecerasNorm,
            String... alias
    ) {
        if (destino.containsKey(campo)) {
            return;
        }
        for (String a : alias) {
            Integer idx = cabecerasNorm.get(a);
            if (idx != null) {
                destino.put(campo, idx);
                return;
            }
        }
    }

    private String extraer(List<String> columnas, Map<String, Integer> mapa, String campo) {
        Integer idx = mapa.get(campo);
        if (idx == null || idx < 0 || idx >= columnas.size()) {
            return null;
        }
        return NormalizacionCrmUtils.limpiarOpcional(columnas.get(idx));
    }

    private char resolverDelimitador(String solicitado, String lineaCabecera) {
        if (solicitado != null && !solicitado.isEmpty()) {
            return solicitado.charAt(0);
        }
        long comas = lineaCabecera.chars().filter(c -> c == ',').count();
        long puntosYComa = lineaCabecera.chars().filter(c -> c == ';').count();
        return puntosYComa > comas ? ';' : ',';
    }

    private String normalizarCabecera(String crudo) {
        return crudo == null ? "" : crudo.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private List<String> parsearLineaCsv(String linea, char delimitador) {
        List<String> celdas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (enComillas) {
                if (c == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        enComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else {
                if (c == '"') {
                    enComillas = true;
                } else if (c == delimitador) {
                    celdas.add(actual.toString().trim());
                    actual.setLength(0);
                } else {
                    actual.append(c);
                }
            }
        }
        celdas.add(actual.toString().trim());
        return celdas;
    }
}
