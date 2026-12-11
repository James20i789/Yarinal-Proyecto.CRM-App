package pe.yarinal.crm.entity.pipeline;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "oportunidad_etapa_historial")
public class OportunidadEtapaHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "oportunidad_id", nullable = false)
    private Oportunidad oportunidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etapa_anterior_id")
    private EtapaPipeline etapaAnterior;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etapa_nueva_id", nullable = false)
    private EtapaPipeline etapaNueva;

    @Column(name = "permanencia_segundos")
    private Long permanenciaSegundos;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "username", length = 50)
    private String username;

    @Column(name = "fecha_cambio", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaCambio = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Oportunidad getOportunidad() {
        return oportunidad;
    }

    public void setOportunidad(Oportunidad oportunidad) {
        this.oportunidad = oportunidad;
    }

    public EtapaPipeline getEtapaAnterior() {
        return etapaAnterior;
    }

    public void setEtapaAnterior(EtapaPipeline etapaAnterior) {
        this.etapaAnterior = etapaAnterior;
    }

    public EtapaPipeline getEtapaNueva() {
        return etapaNueva;
    }

    public void setEtapaNueva(EtapaPipeline etapaNueva) {
        this.etapaNueva = etapaNueva;
    }

    public Long getPermanenciaSegundos() {
        return permanenciaSegundos;
    }

    public void setPermanenciaSegundos(Long permanenciaSegundos) {
        this.permanenciaSegundos = permanenciaSegundos;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Instant getFechaCambio() {
        return fechaCambio;
    }

    public void setFechaCambio(Instant fechaCambio) {
        this.fechaCambio = fechaCambio;
    }
}
