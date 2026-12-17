package pe.yarinal.crm.entity.automatizacion;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
import pe.yarinal.crm.entity.enums.EstadoEnvioCorreo;

@Entity
@Immutable
@Table(name = "envio_correo_log")
public class EnvioCorreoLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regla_ejecucion_id")
    private ReglaEjecucion reglaEjecucion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plantilla_id")
    private PlantillaCorreo plantilla;

    @Column(name = "destinatario", nullable = false, length = 180)
    private String destinatario;

    @Column(name = "asunto_renderizado", nullable = false, length = 250)
    private String asuntoRenderizado;

    @Column(name = "cuerpo_renderizado", nullable = false, length = 4000)
    private String cuerpoRenderizado;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_envio", nullable = false, length = 25)
    private EstadoEnvioCorreo estadoEnvio;

    @Column(name = "detalle_smtp", length = 500)
    private String detalleSmtp;

    @Column(name = "fecha_registro", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaRegistro = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ReglaEjecucion getReglaEjecucion() { return reglaEjecucion; }
    public void setReglaEjecucion(ReglaEjecucion reglaEjecucion) { this.reglaEjecucion = reglaEjecucion; }
    public PlantillaCorreo getPlantilla() { return plantilla; }
    public void setPlantilla(PlantillaCorreo plantilla) { this.plantilla = plantilla; }
    public String getDestinatario() { return destinatario; }
    public void setDestinatario(String destinatario) { this.destinatario = destinatario; }
    public String getAsuntoRenderizado() { return asuntoRenderizado; }
    public void setAsuntoRenderizado(String asuntoRenderizado) { this.asuntoRenderizado = asuntoRenderizado; }
    public String getCuerpoRenderizado() { return cuerpoRenderizado; }
    public void setCuerpoRenderizado(String cuerpoRenderizado) { this.cuerpoRenderizado = cuerpoRenderizado; }
    public EstadoEnvioCorreo getEstadoEnvio() { return estadoEnvio; }
    public void setEstadoEnvio(EstadoEnvioCorreo estadoEnvio) { this.estadoEnvio = estadoEnvio; }
    public String getDetalleSmtp() { return detalleSmtp; }
    public void setDetalleSmtp(String detalleSmtp) { this.detalleSmtp = detalleSmtp; }
    public Instant getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(Instant fechaRegistro) { this.fechaRegistro = fechaRegistro; }
}
