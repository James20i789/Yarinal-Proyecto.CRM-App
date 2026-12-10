package pe.yarinal.crm.service.filtro;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.admin.EquipoMiembro;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.ContactoEmail;
import pe.yarinal.crm.entity.crm.ContactoTelefono;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.Etiqueta;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;
import pe.yarinal.crm.exception.SolicitudInvalidaException;

public final class CrmFiltroSpecifications {

    public static final Map<String, CampoFiltrableConfig> LISTA_BLANCA_CONTACTO = Map.ofEntries(
            Map.entry("id", CampoFiltrableConfig.de("id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("nombres", CampoFiltrableConfig.de("nombres", TipoCampoFiltro.TEXTO)),
            Map.entry("apellidos", CampoFiltrableConfig.de("apellidos", TipoCampoFiltro.TEXTO)),
            Map.entry("tipoDoc", CampoFiltrableConfig.deEnum("tipoDoc", TipoDocumentoIdentidad.class)),
            Map.entry("numDoc", CampoFiltrableConfig.de("numDoc", TipoCampoFiltro.TEXTO)),
            Map.entry("cargo", CampoFiltrableConfig.de("cargo", TipoCampoFiltro.TEXTO)),
            Map.entry("fechaNacimiento", CampoFiltrableConfig.de("fechaNacimiento", TipoCampoFiltro.FECHA_LOCAL)),
            Map.entry("canalPreferido", CampoFiltrableConfig.deEnum("canalPreferido", CanalPreferido.class)),
            Map.entry("cicloVida", CampoFiltrableConfig.deEnum("cicloVida", CicloVidaCrm.class)),
            Map.entry("segmentoRfm", CampoFiltrableConfig.deEnum("segmentoRfm", SegmentoRfm.class)),
            Map.entry("propietarioId", CampoFiltrableConfig.de("propietario.id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("totalComprasCant", CampoFiltrableConfig.de("totalComprasCant", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("totalComprasMonto", CampoFiltrableConfig.de("totalComprasMonto", TipoCampoFiltro.DECIMAL)),
            Map.entry("anonimizado", CampoFiltrableConfig.de("anonimizado", TipoCampoFiltro.BOOLEANO)),
            Map.entry("archivado", CampoFiltrableConfig.de("archivado", TipoCampoFiltro.BOOLEANO)),
            Map.entry("fechaCreacion", CampoFiltrableConfig.de("fechaCreacion", TipoCampoFiltro.INSTANTE_UTC)),
            Map.entry("ultimaActividadEn", CampoFiltrableConfig.de("ultimaActividadEn", TipoCampoFiltro.INSTANTE_UTC)),
            Map.entry("ultimaCompraEn", CampoFiltrableConfig.de("ultimaCompraEn", TipoCampoFiltro.INSTANTE_UTC))
    );

    public static final Map<String, String> CAMPOS_ORDEN_CONTACTO = Map.of(
            "id", "id",
            "nombres", "nombres",
            "apellidos", "apellidos",
            "cicloVida", "cicloVida",
            "segmentoRfm", "segmentoRfm",
            "totalComprasMonto", "totalComprasMonto",
            "ultimaActividadEn", "ultimaActividadEn",
            "fechaCreacion", "fechaCreacion"
    );

    public static final Map<String, CampoFiltrableConfig> LISTA_BLANCA_EMPRESA = Map.ofEntries(
            Map.entry("id", CampoFiltrableConfig.de("id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("razonSocial", CampoFiltrableConfig.de("razonSocial", TipoCampoFiltro.TEXTO)),
            Map.entry("nombreComercial", CampoFiltrableConfig.de("nombreComercial", TipoCampoFiltro.TEXTO)),
            Map.entry("ruc", CampoFiltrableConfig.de("ruc", TipoCampoFiltro.TEXTO)),
            Map.entry("rubro", CampoFiltrableConfig.de("rubro", TipoCampoFiltro.TEXTO)),
            Map.entry("tamano", CampoFiltrableConfig.deEnum("tamano", TamanoEmpresa.class)),
            Map.entry("sitioWeb", CampoFiltrableConfig.de("sitioWeb", TipoCampoFiltro.TEXTO)),
            Map.entry("email", CampoFiltrableConfig.de("email", TipoCampoFiltro.TEXTO)),
            Map.entry("telefono", CampoFiltrableConfig.de("telefono", TipoCampoFiltro.TEXTO)),
            Map.entry("matrizId", CampoFiltrableConfig.de("matriz.id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("propietarioId", CampoFiltrableConfig.de("propietario.id", TipoCampoFiltro.NUMERO_ENTERO)),
            Map.entry("cicloVida", CampoFiltrableConfig.deEnum("cicloVida", CicloVidaCrm.class)),
            Map.entry("archivado", CampoFiltrableConfig.de("archivado", TipoCampoFiltro.BOOLEANO)),
            Map.entry("fechaCreacion", CampoFiltrableConfig.de("fechaCreacion", TipoCampoFiltro.INSTANTE_UTC)),
            Map.entry("ultimaActividadEn", CampoFiltrableConfig.de("ultimaActividadEn", TipoCampoFiltro.INSTANTE_UTC))
    );

    public static final Map<String, String> CAMPOS_ORDEN_EMPRESA = Map.of(
            "id", "id",
            "razonSocial", "razonSocial",
            "ruc", "ruc",
            "rubro", "rubro",
            "tamano", "tamano",
            "cicloVida", "cicloVida",
            "ultimaActividadEn", "ultimaActividadEn",
            "fechaCreacion", "fechaCreacion"
    );

    private CrmFiltroSpecifications() {
    }

    public static void validarRangosFiltro(FiltroRequest filtro) {
        if (filtro == null) {
            return;
        }
        if (filtro.creadoDesde() != null && filtro.creadoHasta() != null
                && filtro.creadoDesde().isAfter(filtro.creadoHasta())) {
            throw new SolicitudInvalidaException("El parametro 'creadoDesde' no puede superar a 'creadoHasta'.");
        }
        if (filtro.montoMin() != null && filtro.montoMax() != null
                && filtro.montoMin().compareTo(filtro.montoMax()) > 0) {
            throw new SolicitudInvalidaException("El parametro 'montoMin' no puede superar a 'montoMax'.");
        }
    }

    public static Specification<Contacto> paraContactos(
            FiltroRequest filtro,
            Long propietarioRestringidoId,
            MotorFiltroUniversal motor,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        validarRangosFiltro(filtro);
        if (filtro != null && filtro.grupoAvanzado() != null) {
            motor.validarGrupo(filtro.grupoAvanzado(), LISTA_BLANCA_CONTACTO, propiedadesFiltrables);
        }

        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            Instant ahora = Instant.now();

            // Excluir registros secundarios absorbidos en una fusion
            predicados.add(cb.isNull(root.get("fusionadoEn")));

            if (propietarioRestringidoId != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), propietarioRestringidoId));
            }

            FiltroRequest f = filtro != null
                    ? filtro
                    : new FiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

            boolean archivado = f.archivado() != null && f.archivado();
            predicados.add(cb.equal(root.get("archivado"), archivado));

            // Nivel 1: busqueda simple por texto y ciclo de vida
            if (f.q() != null && !f.q().isBlank() && query != null) {
                String texto = f.q().trim().toLowerCase(Locale.ROOT);
                String patron = "%" + texto + "%";
                String telLimpio = texto.replaceAll("[^0-9+]", "");

                Subquery<Long> subEmail = query.subquery(Long.class);
                Root<ContactoEmail> ce = subEmail.from(ContactoEmail.class);
                subEmail.select(ce.get("id"));
                subEmail.where(cb.and(
                        cb.equal(ce.get("contacto").get("id"), root.get("id")),
                        cb.like(ce.get("emailNorm"), patron)
                ));

                List<Predicate> coincidenciasTexto = new ArrayList<>();
                coincidenciasTexto.add(cb.like(cb.lower(root.get("nombres")), patron));
                coincidenciasTexto.add(cb.like(cb.lower(root.get("apellidos")), patron));
                coincidenciasTexto.add(cb.like(cb.lower(cb.concat(cb.concat(root.get("nombres"), " "), root.get("apellidos"))), patron));
                coincidenciasTexto.add(cb.like(cb.lower(root.get("numDoc")), patron));
                coincidenciasTexto.add(cb.exists(subEmail));

                if (!telLimpio.isEmpty()) {
                    Subquery<Long> subTel = query.subquery(Long.class);
                    Root<ContactoTelefono> ct = subTel.from(ContactoTelefono.class);
                    subTel.select(ct.get("id"));
                    subTel.where(cb.and(
                            cb.equal(ct.get("contacto").get("id"), root.get("id")),
                            cb.like(ct.get("telefonoNorm"), "%" + telLimpio + "%")
                    ));
                    coincidenciasTexto.add(cb.exists(subTel));
                }
                predicados.add(cb.or(coincidenciasTexto.toArray(Predicate[]::new)));
            }

            if (f.cicloVida() != null) {
                predicados.add(cb.equal(root.get("cicloVida"), f.cicloVida()));
            }

            // Nivel 2: filtros combinados
            if (f.creadoDesde() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), f.creadoDesde()));
            }
            if (f.creadoHasta() != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("fechaCreacion"), f.creadoHasta()));
            }
            if (f.montoMin() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("totalComprasMonto"), f.montoMin()));
            }
            if (f.montoMax() != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("totalComprasMonto"), f.montoMax()));
            }
            if (f.propietarioId() != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), f.propietarioId()));
            }
            if (f.equipoId() != null && query != null) {
                Subquery<Long> subEq = query.subquery(Long.class);
                Root<EquipoMiembro> em = subEq.from(EquipoMiembro.class);
                subEq.select(em.get("usuario").get("id"));
                subEq.where(cb.and(
                        cb.equal(em.get("equipo").get("id"), f.equipoId()),
                        cb.equal(em.get("usuario").get("id"), root.get("propietario").get("id"))
                ));
                predicados.add(cb.exists(subEq));
            }
            if (f.etiquetaIds() != null && !f.etiquetaIds().isEmpty() && query != null) {
                Subquery<Long> subEti = query.subquery(Long.class);
                Root<Contacto> cSub = subEti.from(Contacto.class);
                Join<Contacto, Etiqueta> jEti = cSub.join("etiquetas");
                subEti.select(cSub.get("id"));
                subEti.where(cb.and(
                        cb.equal(cSub.get("id"), root.get("id")),
                        jEti.get("id").in(f.etiquetaIds())
                ));
                predicados.add(cb.exists(subEti));
            }
            if (f.segmentoRfm() != null) {
                predicados.add(cb.equal(root.get("segmentoRfm"), f.segmentoRfm()));
            }
            if (f.creadoUltimosDias() != null) {
                Instant corteCreacion = ahora.minus(f.creadoUltimosDias(), ChronoUnit.DAYS);
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), corteCreacion));
            }
            if (f.sinActividadDias() != null) {
                Instant corteInactividad = ahora.minus(f.sinActividadDias(), ChronoUnit.DAYS);
                predicados.add(cb.or(
                        cb.and(
                                cb.isNull(root.get("ultimaActividadEn")),
                                cb.lessThanOrEqualTo(root.get("fechaCreacion"), corteInactividad)
                        ),
                        cb.lessThanOrEqualTo(root.get("ultimaActividadEn"), corteInactividad)
                ));
            }

            // Nivel 3: grupos AND/OR anidados + propiedades personalizadas
            if (f.grupoAvanzado() != null) {
                predicados.add(motor.construirPredicadoGrupo(
                        f.grupoAvanzado(),
                        root,
                        query,
                        cb,
                        LISTA_BLANCA_CONTACTO,
                        EntidadPersonalizable.CONTACTO,
                        propiedadesFiltrables
                ));
            }

            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    public static Specification<Empresa> paraEmpresas(
            FiltroRequest filtro,
            Long propietarioRestringidoId,
            MotorFiltroUniversal motor,
            Map<String, PropiedadDef> propiedadesFiltrables
    ) {
        validarRangosFiltro(filtro);
        if (filtro != null && filtro.grupoAvanzado() != null) {
            motor.validarGrupo(filtro.grupoAvanzado(), LISTA_BLANCA_EMPRESA, propiedadesFiltrables);
        }

        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            Instant ahora = Instant.now();

            predicados.add(cb.isNull(root.get("fusionadaEn")));

            if (propietarioRestringidoId != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), propietarioRestringidoId));
            }

            FiltroRequest f = filtro != null
                    ? filtro
                    : new FiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

            boolean archivado = f.archivado() != null && f.archivado();
            predicados.add(cb.equal(root.get("archivado"), archivado));

            if (f.q() != null && !f.q().isBlank()) {
                String patron = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("razonSocial")), patron),
                        cb.like(cb.lower(root.get("nombreComercial")), patron),
                        cb.like(cb.lower(root.get("ruc")), patron),
                        cb.like(cb.lower(root.get("email")), patron),
                        cb.like(cb.lower(root.get("telefono")), patron)
                ));
            }
            if (f.cicloVida() != null) {
                predicados.add(cb.equal(root.get("cicloVida"), f.cicloVida()));
            }
            if (f.tamanoEmpresa() != null) {
                predicados.add(cb.equal(root.get("tamano"), f.tamanoEmpresa()));
            }
            if (f.creadoDesde() != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), f.creadoDesde()));
            }
            if (f.creadoHasta() != null) {
                predicados.add(cb.lessThanOrEqualTo(root.get("fechaCreacion"), f.creadoHasta()));
            }
            if (f.propietarioId() != null) {
                predicados.add(cb.equal(root.get("propietario").get("id"), f.propietarioId()));
            }
            if (f.equipoId() != null && query != null) {
                Subquery<Long> subEq = query.subquery(Long.class);
                Root<EquipoMiembro> em = subEq.from(EquipoMiembro.class);
                subEq.select(em.get("usuario").get("id"));
                subEq.where(cb.and(
                        cb.equal(em.get("equipo").get("id"), f.equipoId()),
                        cb.equal(em.get("usuario").get("id"), root.get("propietario").get("id"))
                ));
                predicados.add(cb.exists(subEq));
            }
            if (f.etiquetaIds() != null && !f.etiquetaIds().isEmpty() && query != null) {
                Subquery<Long> subEti = query.subquery(Long.class);
                Root<Empresa> eSub = subEti.from(Empresa.class);
                Join<Empresa, Etiqueta> jEti = eSub.join("etiquetas");
                subEti.select(eSub.get("id"));
                subEti.where(cb.and(
                        cb.equal(eSub.get("id"), root.get("id")),
                        jEti.get("id").in(f.etiquetaIds())
                ));
                predicados.add(cb.exists(subEti));
            }
            if (f.creadoUltimosDias() != null) {
                Instant corteCreacion = ahora.minus(f.creadoUltimosDias(), ChronoUnit.DAYS);
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaCreacion"), corteCreacion));
            }
            if (f.sinActividadDias() != null) {
                Instant corteInactividad = ahora.minus(f.sinActividadDias(), ChronoUnit.DAYS);
                predicados.add(cb.or(
                        cb.and(
                                cb.isNull(root.get("ultimaActividadEn")),
                                cb.lessThanOrEqualTo(root.get("fechaCreacion"), corteInactividad)
                        ),
                        cb.lessThanOrEqualTo(root.get("ultimaActividadEn"), corteInactividad)
                ));
            }

            if (f.grupoAvanzado() != null) {
                predicados.add(motor.construirPredicadoGrupo(
                        f.grupoAvanzado(),
                        root,
                        query,
                        cb,
                        LISTA_BLANCA_EMPRESA,
                        EntidadPersonalizable.EMPRESA,
                        propiedadesFiltrables
                ));
            }

            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }
}
