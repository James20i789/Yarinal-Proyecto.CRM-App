package pe.yarinal.crm.entity.crm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

@Entity
@Table(name = "segmento")
public class Segmento extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "entidad", nullable = false, length = 30)
    private EntidadPersonalizable entidad;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "filtro", nullable = false, columnDefinition = "JSON")
    private FiltroRequest filtro;

    @Column(name = "total_miembros", nullable = false)
    private int totalMiembros = 0;

    @Column(name = "ultimo_calculo", columnDefinition = "DATETIME(6)")
    private Instant ultimoCalculo;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EntidadPersonalizable getEntidad() {
        return entidad;
    }

    public void setEntidad(EntidadPersonalizable entidad) {
        this.entidad = entidad;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public FiltroRequest getFiltro() {
        return filtro;
    }

    public void setFiltro(FiltroRequest filtro) {
        this.filtro = filtro;
    }

    public int getTotalMiembros() {
        return totalMiembros;
    }

    public void setTotalMiembros(int totalMiembros) {
        this.totalMiembros = totalMiembros;
    }

    public Instant getUltimoCalculo() {
        return ultimoCalculo;
    }

    public void setUltimoCalculo(Instant ultimoCalculo) {
        this.ultimoCalculo = ultimoCalculo;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
