package pe.yarinal.crm.entity.crm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;

@Entity
@Table(name = "propiedad_def")
public class PropiedadDef extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "entidad_tipo", nullable = false, length = 20)
    private EntidadPersonalizable entidadTipo;

    @Column(name = "codigo", nullable = false, length = 40)
    private String codigo;

    @Column(name = "etiqueta", nullable = false, length = 80)
    private String etiqueta;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_dato", nullable = false, length = 20)
    private TipoDatoPropiedad tipoDato;

    @Column(name = "obligatorio", nullable = false)
    private boolean obligatorio = false;

    @Column(name = "filtrable", nullable = false)
    private boolean filtrable = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "opciones_json", columnDefinition = "JSON")
    private List<String> opcionesJson;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EntidadPersonalizable getEntidadTipo() {
        return entidadTipo;
    }

    public void setEntidadTipo(EntidadPersonalizable entidadTipo) {
        this.entidadTipo = entidadTipo;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public void setEtiqueta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public TipoDatoPropiedad getTipoDato() {
        return tipoDato;
    }

    public void setTipoDato(TipoDatoPropiedad tipoDato) {
        this.tipoDato = tipoDato;
    }

    public boolean isObligatorio() {
        return obligatorio;
    }

    public void setObligatorio(boolean obligatorio) {
        this.obligatorio = obligatorio;
    }

    public boolean isFiltrable() {
        return filtrable;
    }

    public void setFiltrable(boolean filtrable) {
        this.filtrable = filtrable;
    }

    public List<String> getOpcionesJson() {
        return opcionesJson;
    }

    public void setOpcionesJson(List<String> opcionesJson) {
        this.opcionesJson = opcionesJson;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
