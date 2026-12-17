package pe.yarinal.crm.entity.automatizacion;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
import pe.yarinal.crm.entity.enums.ResultadoEjecucionRegla;

@Entity
@Immutable
@Table(name = "regla_ejecucion")
public class ReglaEjecucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "regla_id", nullable = false)
    private ReglaAutomatizacion regla;

    @Column(name = "clave_idemp", nullable = false, length = 120, unique = true)
    private String claveIdemp;

    @Column(name = "entidad_tipo", nullable = false, length = 30)
    private String entidadTipo;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultado", nullable = false, length = 20)
    private ResultadoEjecucionRegla resultado;

    @Column(name = "detalle", length = 1000)
    private String detalle;

    @Column(name = "fecha_ejecucion", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaEjecucion = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ReglaAutomatizacion getRegla() { return regla; }
    public void setRegla(ReglaAutomatizacion regla) { this.regla = regla; }
    public String getClaveIdemp() { return claveIdemp; }
    public void setClaveIdemp(String claveIdemp) { this.claveIdemp = claveIdemp; }
    public String getEntidadTipo() { return entidadTipo; }
    public void setEntidadTipo(String entidadTipo) { this.entidadTipo = entidadTipo; }
    public Long getEntidadId() { return entidadId; }
    public void setEntidadId(Long entidadId) { this.entidadId = entidadId; }
    public ResultadoEjecucionRegla getResultado() { return resultado; }
    public void setResultado(ResultadoEjecucionRegla resultado) { this.resultado = resultado; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public Instant getFechaEjecucion() { return fechaEjecucion; }
    public void setFechaEjecucion(Instant fechaEjecucion) { this.fechaEjecucion = fechaEjecucion; }
}
