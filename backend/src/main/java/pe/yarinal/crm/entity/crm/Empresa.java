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
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;

@Entity
@BatchSize(size = 50)
@Table(name = "empresa")
public class Empresa extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "razon_social", nullable = false, length = 200)
    private String razonSocial;

    @Column(name = "nombre_comercial", length = 150)
    private String nombreComercial;

    @Column(name = "ruc", unique = true, length = 20)
    private String ruc;

    @Column(name = "rubro", length = 80)
    private String rubro;

    @Enumerated(EnumType.STRING)
    @Column(name = "tamano", length = 20)
    private TamanoEmpresa tamano;

    @Column(name = "sitio_web", length = 255)
    private String sitioWeb;

    @Column(name = "telefono", length = 30)
    private String telefono;

    @Column(name = "email", length = 150)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "matriz_id")
    private Empresa matriz;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "propietario_id")
    private Usuario propietario;

    @Enumerated(EnumType.STRING)
    @Column(name = "ciclo_vida", nullable = false, length = 20)
    private CicloVidaCrm cicloVida = CicloVidaCrm.LEAD;

    @Column(name = "notas", length = 2000)
    private String notas;

    @Column(name = "ultima_actividad_en", columnDefinition = "DATETIME(6)")
    private Instant ultimaActividadEn;

    @Column(name = "archivado", nullable = false)
    private boolean archivado = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fusionada_en_id")
    private Empresa fusionadaEn;

    @BatchSize(size = 50)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "empresa_etiqueta",
            joinColumns = @JoinColumn(name = "empresa_id"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id")
    )
    private Set<Etiqueta> etiquetas = new LinkedHashSet<>();

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "empresa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Direccion> direcciones = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getNombreComercial() {
        return nombreComercial;
    }

    public void setNombreComercial(String nombreComercial) {
        this.nombreComercial = nombreComercial;
    }

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public String getRubro() {
        return rubro;
    }

    public void setRubro(String rubro) {
        this.rubro = rubro;
    }

    public TamanoEmpresa getTamano() {
        return tamano;
    }

    public void setTamano(TamanoEmpresa tamano) {
        this.tamano = tamano;
    }

    public String getSitioWeb() {
        return sitioWeb;
    }

    public void setSitioWeb(String sitioWeb) {
        this.sitioWeb = sitioWeb;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Empresa getMatriz() {
        return matriz;
    }

    public void setMatriz(Empresa matriz) {
        this.matriz = matriz;
    }

    public Usuario getPropietario() {
        return propietario;
    }

    public void setPropietario(Usuario propietario) {
        this.propietario = propietario;
    }

    public CicloVidaCrm getCicloVida() {
        return cicloVida;
    }

    public void setCicloVida(CicloVidaCrm cicloVida) {
        this.cicloVida = cicloVida;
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

    public boolean isArchivado() {
        return archivado;
    }

    public void setArchivado(boolean archivado) {
        this.archivado = archivado;
    }

    public Empresa getFusionadaEn() {
        return fusionadaEn;
    }

    public void setFusionadaEn(Empresa fusionadaEn) {
        this.fusionadaEn = fusionadaEn;
    }

    public Set<Etiqueta> getEtiquetas() {
        return etiquetas;
    }

    public void setEtiquetas(Set<Etiqueta> etiquetas) {
        this.etiquetas = etiquetas;
    }

    public List<Direccion> getDirecciones() {
        return direcciones;
    }

    public void setDirecciones(List<Direccion> direcciones) {
        this.direcciones = direcciones;
    }
}
