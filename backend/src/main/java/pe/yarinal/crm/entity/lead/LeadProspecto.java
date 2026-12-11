package pe.yarinal.crm.entity.lead;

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
import java.time.Instant;
import org.hibernate.annotations.BatchSize;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;

@Entity
@BatchSize(size = 50)
@Table(name = "lead_prospecto")
public class LeadProspecto extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "email_norm", length = 150)
    private String emailNorm;

    @Column(name = "telefono", length = 30)
    private String telefono;

    @Column(name = "telefono_norm", length = 30)
    private String telefonoNorm;

    @Column(name = "empresa_nombre", length = 200)
    private String empresaNombre;

    @Column(name = "empresa_ruc", length = 20)
    private String empresaRuc;

    @Column(name = "cargo", length = 100)
    private String cargo;

    @Enumerated(EnumType.STRING)
    @Column(name = "fuente", nullable = false, length = 20)
    private FuenteLead fuente = FuenteLead.MANUAL;

    @Column(name = "utm_source", length = 100)
    private String utmSource;

    @Column(name = "utm_medium", length = 100)
    private String utmMedium;

    @Column(name = "utm_campaign", length = 120)
    private String utmCampaign;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoLead estado = EstadoLead.NUEVO;

    @Column(name = "motivo_descarte", length = 255)
    private String motivoDescarte;

    @Column(name = "score", nullable = false)
    private int score = 0;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contacto_id")
    private Contacto contactoConvertido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresaConvertida;

    @Column(name = "oportunidad_id")
    private Long oportunidadId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fusionado_en_id")
    private LeadProspecto fusionadoEn;

    @Column(name = "archivado", nullable = false)
    private boolean archivado = false;

    public String getNombreCompleto() {
        return (nombres + " " + apellidos).trim();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEmailNorm() {
        return emailNorm;
    }

    public void setEmailNorm(String emailNorm) {
        this.emailNorm = emailNorm;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getTelefonoNorm() {
        return telefonoNorm;
    }

    public void setTelefonoNorm(String telefonoNorm) {
        this.telefonoNorm = telefonoNorm;
    }

    public String getEmpresaNombre() {
        return empresaNombre;
    }

    public void setEmpresaNombre(String empresaNombre) {
        this.empresaNombre = empresaNombre;
    }

    public String getEmpresaRuc() {
        return empresaRuc;
    }

    public void setEmpresaRuc(String empresaRuc) {
        this.empresaRuc = empresaRuc;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public FuenteLead getFuente() {
        return fuente;
    }

    public void setFuente(FuenteLead fuente) {
        this.fuente = fuente;
    }

    public String getUtmSource() {
        return utmSource;
    }

    public void setUtmSource(String utmSource) {
        this.utmSource = utmSource;
    }

    public String getUtmMedium() {
        return utmMedium;
    }

    public void setUtmMedium(String utmMedium) {
        this.utmMedium = utmMedium;
    }

    public String getUtmCampaign() {
        return utmCampaign;
    }

    public void setUtmCampaign(String utmCampaign) {
        this.utmCampaign = utmCampaign;
    }

    public EstadoLead getEstado() {
        return estado;
    }

    public void setEstado(EstadoLead estado) {
        this.estado = estado;
    }

    public String getMotivoDescarte() {
        return motivoDescarte;
    }

    public void setMotivoDescarte(String motivoDescarte) {
        this.motivoDescarte = motivoDescarte;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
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

    public Contacto getContactoConvertido() {
        return contactoConvertido;
    }

    public void setContactoConvertido(Contacto contactoConvertido) {
        this.contactoConvertido = contactoConvertido;
    }

    public Empresa getEmpresaConvertida() {
        return empresaConvertida;
    }

    public void setEmpresaConvertida(Empresa empresaConvertida) {
        this.empresaConvertida = empresaConvertida;
    }

    public Long getOportunidadId() {
        return oportunidadId;
    }

    public void setOportunidadId(Long oportunidadId) {
        this.oportunidadId = oportunidadId;
    }

    public LeadProspecto getFusionadoEn() {
        return fusionadoEn;
    }

    public void setFusionadoEn(LeadProspecto fusionadoEn) {
        this.fusionadoEn = fusionadoEn;
    }

    public boolean isArchivado() {
        return archivado;
    }

    public void setArchivado(boolean archivado) {
        this.archivado = archivado;
    }
}
