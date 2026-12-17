package pe.yarinal.crm.entity.postventa;

import jakarta.persistence.*;
import java.time.Instant;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EstadoTicket;
import pe.yarinal.crm.entity.enums.PrioridadTicket;
import pe.yarinal.crm.entity.venta.Pedido;

@Entity
@Table(name = "ticket")
public class Ticket extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "serie", nullable = false, length = 20)
    private String serie;

    @Column(name = "numero", nullable = false)
    private Integer numero;

    @Column(name = "codigo_documento", nullable = false, length = 40, unique = true)
    private String codigoDocumento;

    @Column(name = "asunto", nullable = false, length = 200)
    private String asunto;

    @Column(name = "descripcion", length = 2000)
    private String descripcion;

    @Column(name = "categoria", nullable = false, length = 60)
    private String categoria = "SOPORTE_TECNICO";

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = false, length = 15)
    private PrioridadTicket prioridad = PrioridadTicket.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 25)
    private EstadoTicket estado = EstadoTicket.ABIERTO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contacto_id")
    private Contacto contacto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id")
    private Usuario responsable;

    @Column(name = "limite_respuesta", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant limiteRespuesta;

    @Column(name = "limite_resolucion", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant limiteResolucion;

    @Column(name = "primera_respuesta_en", columnDefinition = "DATETIME(6)")
    private Instant primeraRespuestaEn;

    @Column(name = "resuelto_en", columnDefinition = "DATETIME(6)")
    private Instant resueltoEn;

    @Column(name = "cerrado_en", columnDefinition = "DATETIME(6)")
    private Instant cerradoEn;

    @Column(name = "sla_pausado_desde", columnDefinition = "DATETIME(6)")
    private Instant slaPausadoDesde;

    @Column(name = "sla_pausa_segundos", nullable = false)
    private Long slaPausaSegundos = 0L;

    @Column(name = "resolucion_detalle", length = 1000)
    private String resolucionDetalle;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSerie() { return serie; }
    public void setSerie(String serie) { this.serie = serie; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public String getCodigoDocumento() { return codigoDocumento; }
    public void setCodigoDocumento(String codigoDocumento) { this.codigoDocumento = codigoDocumento; }
    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public PrioridadTicket getPrioridad() { return prioridad; }
    public void setPrioridad(PrioridadTicket prioridad) { this.prioridad = prioridad; }
    public EstadoTicket getEstado() { return estado; }
    public void setEstado(EstadoTicket estado) { this.estado = estado; }
    public Contacto getContacto() { return contacto; }
    public void setContacto(Contacto contacto) { this.contacto = contacto; }
    public Empresa getEmpresa() { return empresa; }
    public void setEmpresa(Empresa empresa) { this.empresa = empresa; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public Usuario getResponsable() { return responsable; }
    public void setResponsable(Usuario responsable) { this.responsable = responsable; }
    public Instant getLimiteRespuesta() { return limiteRespuesta; }
    public void setLimiteRespuesta(Instant limiteRespuesta) { this.limiteRespuesta = limiteRespuesta; }
    public Instant getLimiteResolucion() { return limiteResolucion; }
    public void setLimiteResolucion(Instant limiteResolucion) { this.limiteResolucion = limiteResolucion; }
    public Instant getPrimeraRespuestaEn() { return primeraRespuestaEn; }
    public void setPrimeraRespuestaEn(Instant primeraRespuestaEn) { this.primeraRespuestaEn = primeraRespuestaEn; }
    public Instant getResueltoEn() { return resueltoEn; }
    public void setResueltoEn(Instant resueltoEn) { this.resueltoEn = resueltoEn; }
    public Instant getCerradoEn() { return cerradoEn; }
    public void setCerradoEn(Instant cerradoEn) { this.cerradoEn = cerradoEn; }
    public Instant getSlaPausadoDesde() { return slaPausadoDesde; }
    public void setSlaPausadoDesde(Instant slaPausadoDesde) { this.slaPausadoDesde = slaPausadoDesde; }
    public Long getSlaPausaSegundos() { return slaPausaSegundos; }
    public void setSlaPausaSegundos(Long slaPausaSegundos) { this.slaPausaSegundos = slaPausaSegundos; }
    public String getResolucionDetalle() { return resolucionDetalle; }
    public void setResolucionDetalle(String resolucionDetalle) { this.resolucionDetalle = resolucionDetalle; }
}
