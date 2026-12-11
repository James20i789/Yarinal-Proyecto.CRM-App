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
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;

@Entity
@Table(name = "etapa_pipeline")
public class EtapaPipeline extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pipeline_id", nullable = false)
    private Pipeline pipeline;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Column(name = "probabilidad", nullable = false, precision = 5, scale = 2)
    private BigDecimal probabilidad = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoEtapaPipeline tipo = TipoEtapaPipeline.ABIERTA;

    @Column(name = "color", length = 20)
    private String color;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "campos_obligatorios", columnDefinition = "JSON")
    private List<String> camposObligatorios = new ArrayList<>();

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Pipeline getPipeline() {
        return pipeline;
    }

    public void setPipeline(Pipeline pipeline) {
        this.pipeline = pipeline;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public BigDecimal getProbabilidad() {
        return probabilidad;
    }

    public void setProbabilidad(BigDecimal probabilidad) {
        this.probabilidad = probabilidad;
    }

    public TipoEtapaPipeline getTipo() {
        return tipo;
    }

    public void setTipo(TipoEtapaPipeline tipo) {
        this.tipo = tipo;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public List<String> getCamposObligatorios() {
        return camposObligatorios;
    }

    public void setCamposObligatorios(List<String> camposObligatorios) {
        this.camposObligatorios = camposObligatorios != null ? camposObligatorios : new ArrayList<>();
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
