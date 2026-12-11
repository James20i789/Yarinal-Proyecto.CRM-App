package pe.yarinal.crm.entity.catalogo;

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

@Entity
@Table(name = "producto_kit_componente")
public class ProductoKitComponente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kit_producto_id", nullable = false)
    private Producto kitProducto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "componente_variante_id", nullable = false)
    private ProductoVariante componenteVariante;

    @Column(name = "cantidad", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantidad;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Producto getKitProducto() { return kitProducto; }
    public void setKitProducto(Producto kitProducto) { this.kitProducto = kitProducto; }
    public ProductoVariante getComponenteVariante() { return componenteVariante; }
    public void setComponenteVariante(ProductoVariante componenteVariante) { this.componenteVariante = componenteVariante; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
}
