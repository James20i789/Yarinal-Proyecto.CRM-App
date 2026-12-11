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
import java.math.BigDecimal;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;

@Entity
@Table(name = "conteo_fisico_linea")
public class ConteoFisicoLinea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conteo_id", nullable = false)
    private ConteoFisico conteo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variante_id", nullable = false)
    private ProductoVariante variante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ubicacion_id", nullable = false)
    private Ubicacion ubicacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private LoteSerie lote;

    @Column(name = "cant_sistema", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantSistema = BigDecimal.ZERO;

    @Column(name = "cant_contada", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantContada = BigDecimal.ZERO;

    @Column(name = "diferencia", nullable = false, precision = 15, scale = 4)
    private BigDecimal diferencia = BigDecimal.ZERO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ConteoFisico getConteo() { return conteo; }
    public void setConteo(ConteoFisico conteo) { this.conteo = conteo; }
    public ProductoVariante getVariante() { return variante; }
    public void setVariante(ProductoVariante variante) { this.variante = variante; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public void setUbicacion(Ubicacion ubicacion) { this.ubicacion = ubicacion; }
    public LoteSerie getLote() { return lote; }
    public void setLote(LoteSerie lote) { this.lote = lote; }
    public BigDecimal getCantSistema() { return cantSistema; }
    public void setCantSistema(BigDecimal cantSistema) { this.cantSistema = cantSistema; }
    public BigDecimal getCantContada() { return cantContada; }
    public void setCantContada(BigDecimal cantContada) { this.cantContada = cantContada; }
    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }
}
