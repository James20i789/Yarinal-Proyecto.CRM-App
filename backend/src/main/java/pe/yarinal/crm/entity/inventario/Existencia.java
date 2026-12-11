package pe.yarinal.crm.entity.inventario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;

@Entity
@Table(name = "existencia")
public class Existencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variante_id", nullable = false)
    private ProductoVariante variante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ubicacion_id", nullable = false)
    private Ubicacion ubicacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private LoteSerie lote;

    @Column(name = "lote_key", nullable = false)
    private Long loteKey = 0L;

    @Column(name = "cant_fisica", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantFisica = BigDecimal.ZERO;

    @Column(name = "cant_reservada", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantReservada = BigDecimal.ZERO;

    @Column(name = "fecha_actualizacion", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaActualizacion = Instant.now();

    @Version
    @Column(name = "version", nullable = false)
    private Integer version = 0;

    public BigDecimal getCantDisponible() {
        return cantFisica.subtract(cantReservada);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProductoVariante getVariante() { return variante; }
    public void setVariante(ProductoVariante variante) { this.variante = variante; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public void setUbicacion(Ubicacion ubicacion) { this.ubicacion = ubicacion; }
    public LoteSerie getLote() { return lote; }
    public void setLote(LoteSerie lote) { this.lote = lote; }
    public Long getLoteKey() { return loteKey; }
    public void setLoteKey(Long loteKey) { this.loteKey = loteKey; }
    public BigDecimal getCantFisica() { return cantFisica; }
    public void setCantFisica(BigDecimal cantFisica) { this.cantFisica = cantFisica; }
    public BigDecimal getCantReservada() { return cantReservada; }
    public void setCantReservada(BigDecimal cantReservada) { this.cantReservada = cantReservada; }
    public Instant getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(Instant fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
