package pe.yarinal.crm.entity.crm;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;

@Entity
@BatchSize(size = 50)
@Table(name = "contacto")
public class Contacto extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_doc", length = 20)
    private TipoDocumentoIdentidad tipoDoc;

    @Column(name = "num_doc", length = 30)
    private String numDoc;

    @Column(name = "cargo", length = 100)
    private String cargo;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal_preferido", nullable = false, length = 20)
    private CanalPreferido canalPreferido = CanalPreferido.EMAIL;

    @Enumerated(EnumType.STRING)
    @Column(name = "ciclo_vida", nullable = false, length = 20)
    private CicloVidaCrm cicloVida = CicloVidaCrm.LEAD;

    @Enumerated(EnumType.STRING)
    @Column(name = "segmento_rfm", nullable = false, length = 20)
    private SegmentoRfm segmentoRfm = SegmentoRfm.NUEVO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "propietario_id")
    private Usuario propietario;

    @Column(name = "notas", length = 2000)
    private String notas;

    @Column(name = "ultima_actividad_en", columnDefinition = "DATETIME(6)")
    private Instant ultimaActividadEn;

    @Column(name = "ultima_compra_en", columnDefinition = "DATETIME(6)")
    private Instant ultimaCompraEn;

    @Column(name = "total_compras_cant", nullable = false)
    private int totalComprasCant = 0;

    @Column(name = "total_compras_monto", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalComprasMonto = BigDecimal.ZERO;

    @Column(name = "anonimizado", nullable = false)
    private boolean anonimizado = false;

    @Column(name = "archivado", nullable = false)
    private boolean archivado = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fusionado_en_id")
    private Contacto fusionadoEn;

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ContactoEmail> emails = new ArrayList<>();

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ContactoTelefono> telefonos = new ArrayList<>();

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Direccion> direcciones = new ArrayList<>();

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "contacto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ContactoEmpresa> empresas = new LinkedHashSet<>();

    @BatchSize(size = 50)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "contacto_etiqueta",
            joinColumns = @JoinColumn(name = "contacto_id"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id")
    )
    private Set<Etiqueta> etiquetas = new LinkedHashSet<>();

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

    public TipoDocumentoIdentidad getTipoDoc() {
        return tipoDoc;
    }

    public void setTipoDoc(TipoDocumentoIdentidad tipoDoc) {
        this.tipoDoc = tipoDoc;
    }

    public String getNumDoc() {
        return numDoc;
    }

    public void setNumDoc(String numDoc) {
        this.numDoc = numDoc;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public CanalPreferido getCanalPreferido() {
        return canalPreferido;
    }

    public void setCanalPreferido(CanalPreferido canalPreferido) {
        this.canalPreferido = canalPreferido;
    }

    public CicloVidaCrm getCicloVida() {
        return cicloVida;
    }

    public void setCicloVida(CicloVidaCrm cicloVida) {
        this.cicloVida = cicloVida;
    }

    public SegmentoRfm getSegmentoRfm() {
        return segmentoRfm;
    }

    public void setSegmentoRfm(SegmentoRfm segmentoRfm) {
        this.segmentoRfm = segmentoRfm;
    }

    public Usuario getPropietario() {
        return propietario;
    }

    public void setPropietario(Usuario propietario) {
        this.propietario = propietario;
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

    public Instant getUltimaCompraEn() {
        return ultimaCompraEn;
    }

    public void setUltimaCompraEn(Instant ultimaCompraEn) {
        this.ultimaCompraEn = ultimaCompraEn;
    }

    public int getTotalComprasCant() {
        return totalComprasCant;
    }

    public void setTotalComprasCant(int totalComprasCant) {
        this.totalComprasCant = totalComprasCant;
    }

    public BigDecimal getTotalComprasMonto() {
        return totalComprasMonto;
    }

    public void setTotalComprasMonto(BigDecimal totalComprasMonto) {
        this.totalComprasMonto = totalComprasMonto;
    }

    public boolean isAnonimizado() {
        return anonimizado;
    }

    public void setAnonimizado(boolean anonimizado) {
        this.anonimizado = anonimizado;
    }

    public boolean isArchivado() {
        return archivado;
    }

    public void setArchivado(boolean archivado) {
        this.archivado = archivado;
    }

    public Contacto getFusionadoEn() {
        return fusionadoEn;
    }

    public void setFusionadoEn(Contacto fusionadoEn) {
        this.fusionadoEn = fusionadoEn;
    }

    public List<ContactoEmail> getEmails() {
        return emails;
    }

    public void setEmails(List<ContactoEmail> emails) {
        this.emails = emails;
    }

    public List<ContactoTelefono> getTelefonos() {
        return telefonos;
    }

    public void setTelefonos(List<ContactoTelefono> telefonos) {
        this.telefonos = telefonos;
    }

    public List<Direccion> getDirecciones() {
        return direcciones;
    }

    public void setDirecciones(List<Direccion> direcciones) {
        this.direcciones = direcciones;
    }

    public Set<ContactoEmpresa> getEmpresas() {
        return empresas;
    }

    public void setEmpresas(Set<ContactoEmpresa> empresas) {
        this.empresas = empresas;
    }

    public Set<Etiqueta> getEtiquetas() {
        return etiquetas;
    }

    public void setEtiquetas(Set<Etiqueta> etiquetas) {
        this.etiquetas = etiquetas;
    }
}
