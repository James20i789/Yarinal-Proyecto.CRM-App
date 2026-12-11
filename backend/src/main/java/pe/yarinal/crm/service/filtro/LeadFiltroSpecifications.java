package pe.yarinal.crm.service.filtro;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;
import pe.yarinal.crm.dto.lead.request.FiltroLeadRequest;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.exception.SolicitudInvalidaException;

public final class LeadFiltroSpecifications {

    public static final Map<String, CampoFiltrableConfig> LISTA_BLANCA_LEAD = Map.ofEntries(
            Map.entry("id", CampoFiltrableConfig.de("id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("nombres", CampoFiltrableConfig.de("nombres", TipoCampoFiltro.TEXTO)),
            Map.entry("apellidos", CampoFiltrableConfig.de("apellidos", TipoCampoFiltro.TEXTO)),
            Map.entry("email", CampoFiltrableConfig.de("emailNorm", TipoCampoFiltro.TEXTO)),
            Map.entry("telefono", CampoFiltrableConfig.de("telefonoNorm", TipoCampoFiltro.TEXTO)),
            Map.entry("empresaNombre", CampoFiltrableConfig.de("empresaNombre", TipoCampoFiltro.TEXTO)),
            Map.entry("cargo", CampoFiltrableConfig.de("cargo", TipoCampoFiltro.TEXTO)),
            Map.entry("fuente", CampoFiltrableConfig.deEnum("fuente", FuenteLead.class)),
            Map.entry("utmSource", CampoFiltrableConfig.de("utmSource", TipoCampoFiltro.TEXTO)),
            Map.entry("utmMedium", CampoFiltrableConfig.de("utmMedium", TipoCampoFiltro.TEXTO)),
            Map.entry("utmCampaign", CampoFiltrableConfig.de("utmCampaign", TipoCampoFiltro.TEXTO)),
            Map.entry("estado", CampoFiltrableConfig.deEnum("estado", EstadoLead.class)),
            Map.entry("score", CampoFiltrableConfig.de("score", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("propietarioId", CampoFiltrableConfig.de("propietario.id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("equipoId", CampoFiltrableConfig.de("equipo.id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("archivado", CampoFiltrableConfig.de("archivado", TipoCampoFiltro.BOOLEANO)),
            Map.entry("fechaCreacion", CampoFiltrableConfig.de("fechaCreacion", TipoCampoFiltro.INSTANTE_UTC)),
            Map.entry("ultimaActividadEn", CampoFiltrableConfig.de("ultimaActividadEn", TipoCampoFiltro.INSTANTE_UTC))
    );

    public static final Map<String, String> CAMPOS_ORDEN_LEAD = Map.of(
            "id", "id",
            "nombres", "nombres",
            "apellidos", "apellidos",
            "estado", "estado",
            "fuente", "fuente",
            "score", "score",
            "ultimaActividadEn", "ultimaActividadEn",
            "fechaCreacion", "fechaCreacion"
    );

    private LeadFiltroSpecifications() {
    }

    public static Specification<LeadProspecto> paraLeads(
            FiltroLeadRequest filtro,
            Long propietarioRestringidoId,
            MotorFiltroUniversal motor
    ) {
        if (filtro != null) {
            if (filtro.creadoDesde() != null && filtro.creadoHasta() != null
                    && filtro.creadoDesde().isAfter(filtro.creadoHasta())) {
                throw new SolicitudInvalidaException("El parametro 'creadoDesde' no puede superar a 'creadoHasta'.");
            }
            if (filtro.scoreMin() != null && filtro.scoreMax() != null && filtro.scoreMin() > filtro.scoreMax()) {
                throw new SolicitudInvalidaException("El parametro 'scoreMin' no puede superar a 'scoreMax'.");
            }
            if (filtro.grupoAvanzado() != null) {
                motor.validarGrupo(filtro.grupoAvanzado(), LISTA_BLANCA_LEAD, Map.of());
            }
        }

        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            Instant ahora = Instant.now();

            predicados.add(cb.isNull(root.get("fusionadoEn")));

            if (propietarioRestringidoId != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), propietarioRestringidoId));
            }

            FiltroLeadRequest f = filtro != null
                    ? filtro
                    : new FiltroLeadRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

            boolean archivado = f.archivado() != null && f.archivado();
            predicados.add(cb.equal(root.get("archivado"), archivado));

            if (f.q() != null && !f.q().isBlank()) {
                String texto = f.q().trim().toLowerCase(Locale.ROOT);
                String patron = "%" + texto + "%";
                String telLimpio = texto.replaceAll("[^0-9+]", "");

                List<Predicate> ored = new ArrayList<>();
                ored.add(cb.like(cb.lower(root.get("nombres")), patron));
                ored.add(cb.like(cb.lower(root.get("apellidos")), patron));
                ored.add(cb.like(cb.lower(cb.concat(cb.concat(root.get("nombres"), " "), root.get("apellidos"))), patron));
                ored.add(cb.like(cb.lower(root.get("emailNorm")), patron));
                ored.add(cb.like(cb.lower(root.get("empresaNombre")), patron));
                if (!telLimpio.isEmpty()) {
                    ored.add(cb.like(root.get("telefonoNorm"), "%" + telLimpio + "%"));
                }
                predicados.add(cb.or(ored.toArray(Predicate[]::new)));
            }

            if (f.estado() != null) {
                predicados.add(cb.equal(root.get("estado"), f.estado()));
            }
            if (f.fuente() != null) {
                predicados.add(cb.equal(root.get("fuente"), f.fuente()));
            }
            if (f.utmSource() != null && !f.utmSource().isBlank()) {
                predicados.add(cb.equal(cb.lower(root.get("utmSource")), f.utmSource().trim().toLowerCase(Locale.ROOT)));
            }
            if (f.utmCampaign() != null && !f.utmCampaign().isBlank()) {
                predicados.add(cb.like(cb.lower(root.get("utmCampaign")), "%" + f.utmCampaign().trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (f.scoreMin() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("score"), f.scoreMin()));
            }
            if (f.scoreMax() != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("score"), f.scoreMax()));
            }
            if (f.propietarioId() != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), f.propietarioId()));
            }
            if (f.equipoId() != null) {
                predicados.add(cb.equal(root.get("equipo").get("id"), f.equipoId()));
            }
            if (f.creadoDesde() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), f.creadoDesde()));
            }
            if (f.creadoHasta() != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("fechaCreacion"), f.creadoHasta()));
            }
            if (f.creadoUltimosDias() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), ahora.minus(f.creadoUltimosDias(), ChronoUnit.DAYS)));
            }
            if (f.sinActividadDias() != null) {
                Instant corte = ahora.minus(f.sinActividadDias(), ChronoUnit.DAYS);
                predicados.add(cb.or(
                        cb.and(cb.isNull(root.get("ultimaActividadEn")), cb.lessThanOrEqualTo(root.get("fechaCreacion"), corte)),
                        cb.lessThanOrEqualTo(root.get("ultimaActividadEn"), corte)
                ));
            }
            if (f.grupoAvanzado() != null) {
                predicados.add(motor.construirPredicadoGrupo(
                        f.grupoAvanzado(), root, query, cb, LISTA_BLANCA_LEAD, null, Map.of()
                ));
            }

            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }
}
