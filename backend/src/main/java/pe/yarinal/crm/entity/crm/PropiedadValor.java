package pe.yarinal.crm.entity.crm;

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
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

@Entity
@Table(name = "propiedad_valor")
public class PropiedadValor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "definicion_id", nullable = false)
    private PropiedadDef definicion;

    @Enumerated(EnumType.STRING)
    @Column(name = "entidad_tipo", nullable = false, length = 20)
    private EntidadPersonalizable entidadTipo;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    @Column(name = "valor_texto", length = 500)
    private String valorTexto;

    @Column(name = "valor_numero", precision = 15, scale = 4)
    private BigDecimal valorNumero;

    @Column(name = "valor_fecha")
    private LocalDate valorFecha;

    @Column(name = "valor_booleano")
    private Boolean valorBooleano;

    @Column(name = "fecha_actualizacion", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaActualizacion = Instant.now();

    public String valorComoTexto() {
        if (valorTexto != null) {
            return valorTexto;
        }
        if (valorNumero != null) {
            return valorNumero.stripTrailingZeros().toPlainString();
        }
        if (valorFecha != null) {
            return valorFecha.toString();
        }
        if (valorBooleano != null) {
            return valorBooleano.toString();
        }
        return null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PropiedadDef getDefinicion() {
        return definicion;
    }

    public void setDefinicion(PropiedadDef definicion) {
        this.definicion = definicion;
    }

    public EntidadPersonalizable getEntidadTipo() {
        return entidadTipo;
    }

    public void setEntidadTipo(EntidadPersonalizable entidadTipo) {
        this.entidadTipo = entidadTipo;
    }

    public Long getEntidadId() {
        return entidadId;
    }

    public void setEntidadId(Long entidadId) {
        this.entidadId = entidadId;
    }

    public String getValorTexto() {
        return valorTexto;
    }

    public void setValorTexto(String valorTexto) {
        this.valorTexto = valorTexto;
    }

    public BigDecimal getValorNumero() {
        return valorNumero;
    }

    public void setValorNumero(BigDecimal valorNumero) {
        this.valorNumero = valorNumero;
    }

    public LocalDate getValorFecha() {
        return valorFecha;
    }

    public void setValorFecha(LocalDate valorFecha) {
        this.valorFecha = valorFecha;
    }

    public Boolean getValorBooleano() {
        return valorBooleano;
    }

    public void setValorBooleano(Boolean valorBooleano) {
        this.valorBooleano = valorBooleano;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(Instant fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
