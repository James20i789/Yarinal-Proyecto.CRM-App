package pe.yarinal.crm.entity.venta;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import pe.yarinal.crm.entity.inventario.Existencia;

@Entity
@Table(name = "reserva_stock")
public class ReservaStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_linea_id", nullable = false)
    private PedidoLinea pedidoLinea;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "existencia_id", nullable = false)
    private Existencia existencia;

    @Column(name = "cantidad_reservada", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantidadReservada;

    @Column(name = "cantidad_despachada", nullable = false, precision = 15, scale = 4)
    private BigDecimal cantidadDespachada = BigDecimal.ZERO;

    @Column(name = "activa", nullable = false)
    private boolean activa = true;

    @Column(name = "fecha_creacion", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaCreacion = Instant.now();

    public BigDecimal getCantidadPendiente() {
        return cantidadReservada.subtract(cantidadDespachada);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public PedidoLinea getPedidoLinea() { return pedidoLinea; }
    public void setPedidoLinea(PedidoLinea pedidoLinea) { this.pedidoLinea = pedidoLinea; }
    public Existencia getExistencia() { return existencia; }
    public void setExistencia(Existencia existencia) { this.existencia = existencia; }
    public BigDecimal getCantidadReservada() { return cantidadReservada; }
    public void setCantidadReservada(BigDecimal cantidadReservada) { this.cantidadReservada = cantidadReservada; }
    public BigDecimal getCantidadDespachada() { return cantidadDespachada; }
    public void setCantidadDespachada(BigDecimal cantidadDespachada) { this.cantidadDespachada = cantidadDespachada; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public Instant getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Instant fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
