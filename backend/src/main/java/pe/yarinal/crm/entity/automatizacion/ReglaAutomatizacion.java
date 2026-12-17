package pe.yarinal.crm.entity.automatizacion;

import jakarta.persistence.*;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.DisparadorAutomatizacion;

@Entity
@Table(name = "regla_automatizacion")
public class ReglaAutomatizacion extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "codigo", nullable = false, length = 50, unique = true)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "disparador", nullable = false, length = 40)
    private DisparadorAutomatizacion disparador;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "condiciones_json", columnDefinition = "JSON")
    private Map<String, Object> condiciones;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "acciones_json", nullable = false, columnDefinition = "JSON")
    private Map<String, Object> acciones;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plantilla_id")
    private PlantillaCorreo plantilla;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public DisparadorAutomatizacion getDisparador() { return disparador; }
    public void setDisparador(DisparadorAutomatizacion disparador) { this.disparador = disparador; }
    public Map<String, Object> getCondiciones() { return condiciones; }
    public void setCondiciones(Map<String, Object> condiciones) { this.condiciones = condiciones; }
    public Map<String, Object> getAcciones() { return acciones; }
    public void setAcciones(Map<String, Object> acciones) { this.acciones = acciones; }
    public PlantillaCorreo getPlantilla() { return plantilla; }
    public void setPlantilla(PlantillaCorreo plantilla) { this.plantilla = plantilla; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
