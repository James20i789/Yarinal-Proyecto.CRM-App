package pe.yarinal.crm.service.crm;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.entity.admin.ParametroSistema;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.repository.admin.ParametroSistemaRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.service.common.AuditoriaService;

@Service
public class SegmentacionRfmService {

    private final ParametroSistemaRepository parametroRepository;
    private final ContactoRepository contactoRepository;
    private final AuditoriaService auditoriaService;

    public SegmentacionRfmService(
            ParametroSistemaRepository parametroRepository,
            ContactoRepository contactoRepository,
            AuditoriaService auditoriaService
    ) {
        this.parametroRepository = parametroRepository;
        this.contactoRepository = contactoRepository;
        this.auditoriaService = auditoriaService;
    }

    public UmbralesRfm cargarUmbrales() {
        int diasVip = leerEntero("crm.rfm_dias_vip", 30);
        BigDecimal montoVip = leerDecimal("crm.rfm_monto_vip", new BigDecimal("5000.00"));
        int comprasFrecuente = leerEntero("crm.rfm_compras_frecuente", 3);
        int diasRiesgo = leerEntero("crm.rfm_dias_riesgo", 90);
        int diasInactivo = leerEntero("crm.rfm_dias_inactivo", 180);
        return new UmbralesRfm(diasVip, montoVip, comprasFrecuente, diasRiesgo, diasInactivo);
    }

    public SegmentoRfm calcularSegmento(Contacto contacto, UmbralesRfm umbrales, Instant referenciaUtc) {
        if (contacto.isAnonimizado() || contacto.getCicloVida() == CicloVidaCrm.INACTIVO) {
            return SegmentoRfm.INACTIVO;
        }

        int compras = contacto.getTotalComprasCant();
        BigDecimal monto = contacto.getTotalComprasMonto() != null
                ? contacto.getTotalComprasMonto()
                : BigDecimal.ZERO;
        Instant ultimaCompra = contacto.getUltimaCompraEn();

        if (compras <= 0 || ultimaCompra == null) {
            Instant baseActividad = contacto.getUltimaActividadEn() != null
                    ? contacto.getUltimaActividadEn()
                    : contacto.getFechaCreacion();
            if (baseActividad != null) {
                long diasSinActividad = ChronoUnit.DAYS.between(baseActividad, referenciaUtc);
                if (diasSinActividad >= umbrales.diasInactivo()) {
                    return SegmentoRfm.INACTIVO;
                }
            }
            return SegmentoRfm.NUEVO;
        }

        long recenciaDias = Math.max(0L, ChronoUnit.DAYS.between(ultimaCompra, referenciaUtc));
        if (recenciaDias >= umbrales.diasInactivo()) {
            return SegmentoRfm.INACTIVO;
        }
        if (recenciaDias >= umbrales.diasRiesgo()) {
            return SegmentoRfm.EN_RIESGO;
        }

        boolean cumpleMontoOFrecuenciaAlta = monto.compareTo(umbrales.montoVip()) >= 0
                || compras >= (umbrales.comprasFrecuente() * 2);
        if (recenciaDias <= umbrales.diasVip() && cumpleMontoOFrecuenciaAlta) {
            return SegmentoRfm.VIP;
        }

        if (compras >= umbrales.comprasFrecuente() || monto.compareTo(umbrales.montoVip()) >= 0) {
            return SegmentoRfm.FRECUENTE;
        }

        return SegmentoRfm.NUEVO;
    }

    @Transactional
    public int recalcularTodos(String ipHash) {
        UmbralesRfm umbrales = cargarUmbrales();
        Instant ahora = Instant.now();
        List<Contacto> activos = contactoRepository.findByAnonimizadoFalseAndFusionadoEnIsNull();

        int actualizados = 0;
        for (Contacto c : activos) {
            SegmentoRfm calculado = calcularSegmento(c, umbrales, ahora);
            if (c.getSegmentoRfm() != calculado) {
                c.setSegmentoRfm(calculado);
                actualizados++;
            }
        }

        auditoriaService.registrar(
                "CONTACTO",
                null,
                "RECALCULAR_RFM",
                ipHash,
                Map.of("evaluados", activos.size(), "actualizados", actualizados)
        );
        return actualizados;
    }

    private int leerEntero(String clave, int respaldo) {
        return parametroRepository.findByClave(clave)
                .map(ParametroSistema::getValor)
                .map(v -> {
                    try {
                        return Integer.parseInt(v.trim());
                    } catch (NumberFormatException ex) {
                        return respaldo;
                    }
                })
                .orElse(respaldo);
    }

    private BigDecimal leerDecimal(String clave, BigDecimal respaldo) {
        return parametroRepository.findByClave(clave)
                .map(ParametroSistema::getValor)
                .map(v -> {
                    try {
                        return new BigDecimal(v.trim());
                    } catch (NumberFormatException ex) {
                        return respaldo;
                    }
                })
                .orElse(respaldo);
    }

    public record UmbralesRfm(
            int diasVip,
            BigDecimal montoVip,
            int comprasFrecuente,
            int diasRiesgo,
            int diasInactivo
    ) {
    }
}
