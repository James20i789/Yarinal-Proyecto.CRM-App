package pe.yarinal.crm.entity.pipeline;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.lead.LeadProspecto;

@Entity
@Table(name = "oportunidad")
public class Oportunidad extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 200)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pipeline_id", nullable = false)
    private Pipeline pipeline;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etapa_id", nullable = false)
    private EtapaPipeline etapa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contacto_id")
    private Contacto contacto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_origen_id")
    private LeadProspecto leadOrigen;

    @Column(name = "monto", nullable = false, precision = 15, scale = 2)
    private BigDecimal monto = BigDecimal.ZERO;

    @Column(name = "moneda", nullable = false, length = 3, columnDefinition = "CHAR(3)")
    private String moneda = "PEN";

    @Column(name = "probabilidad", nullable = false, precision = 5, scale = 2)
    private BigDecimal probabilidad = BigDecimal.ZERO;

    @Column(name = "fecha_cierre_esp")
    private LocalDate fechaCierreEsp;

    @Column(name = "fecha_cierre_real", columnDefinition = "DATETIME(6)")
    private Instant fechaCierreReal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoOportunidad estado = EstadoOportunidad.ABIERTA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "motivo_cierre_id")
    private MotivoCierre motivoCierre;

    @Column(name = "motivo_cierre_detalle", length = 500)
    private String motivoCierreDetalle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "propietario_id")
    private Usuario propietario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id")
    private Equipo equipo;

    @Column(name = "notas", length = 2000)
    private String notas;

    @Column(name = "ultima_actividad_en", columnDefinition = "DATETIME(6)")
    private Instant ultimaActividadEn;

    @Column(name = "etapa_ingresada_en", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant etapaIngresadaEn = Instant.now();

    @Column(name = "archivado", nullable = false)
    private boolean archivado = false;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Pipeline getPipeline() {
        return pipeline;
    }

    public void setPipeline(Pipeline pipeline) {
        this.pipeline = pipeline;
    }

    public EtapaPipeline getEtapa() {
        return etapa;
    }

    public void setEtapa(EtapaPipeline etapa) {
        this.etapa = etapa;
    }

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public LeadProspecto getLeadOrigen() {
        return leadOrigen;
    }

    public void setLeadOrigen(LeadProspecto leadOrigen) {
        this.leadOrigen = leadOrigen;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public BigDecimal getProbabilidad() {
        return probabilidad;
    }

    public void setProbabilidad(BigDecimal probabilidad) {
        this.probabilidad = probabilidad;
    }

    public LocalDate getFechaCierreEsp() {
        return fechaCierreEsp;
    }

    public void setFechaCierreEsp(LocalDate fechaCierreEsp) {
        this.fechaCierreEsp = fechaCierreEsp;
    }

    public Instant getFechaCierreReal() {
        return fechaCierreReal;
    }

    public void setFechaCierreReal(Instant fechaCierreReal) {
        this.fechaCierreReal = fechaCierreReal;
    }

    public EstadoOportunidad getEstado() {
        return estado;
    }

    public void setEstado(EstadoOportunidad estado) {
        this.estado = estado;
    }

    public MotivoCierre getMotivoCierre() {
        return motivoCierre;
    }

    public void setMotivoCierre(MotivoCierre motivoCierre) {
        this.motivoCierre = motivoCierre;
    }

    public String getMotivoCierreDetalle() {
        return motivoCierreDetalle;
    }

    public void setMotivoCierreDetalle(String motivoCierreDetalle) {
        this.motivoCierreDetalle = motivoCierreDetalle;
    }

    public Usuario getPropietario() {
        return propietario;
    }

    public void setPropietario(Usuario propietario) {
        this.propietario = propietario;
    }

    public Equipo getEquipo() {
        return equipo;
    }

    public void setEquipo(Equipo equipo) {
        this.equipo = equipo;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }

    public Instant getUltimaActividadEn() {
        return ultimaActividadEn;
    }

    public void setUltimaActividadEn(Instant ultimaActividadEn) {
        this.ultimaActividadEn = ultimaActividadEn;
    }

    public Instant getEtapaIngresadaEn() {
        return etapaIngresadaEn;
    }

    public void setEtapaIngresadaEn(Instant etapaIngresadaEn) {
        this.etapaIngresadaEn = etapaIngresadaEn;
    }

    public boolean isArchivado() {
        return archivado;
    }

    public void setArchivado(boolean archivado) {
        this.archivado = archivado;
    }
}
