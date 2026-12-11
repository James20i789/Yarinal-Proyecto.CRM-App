package pe.yarinal.crm.entity.lead;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.CriterioScoringLead;

@Entity
@Table(name = "regla_scoring_lead")
public class ReglaScoringLead extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "codigo", nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "criterio", nullable = false, length = 30)
    private CriterioScoringLead criterio;

    @Column(name = "valor_criterio", length = 100)
    private String valorCriterio;

    @Column(name = "puntos", nullable = false)
    private int puntos;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public CriterioScoringLead getCriterio() {
        return criterio;
    }

    public void setCriterio(CriterioScoringLead criterio) {
        this.criterio = criterio;
    }

    public String getValorCriterio() {
        return valorCriterio;
    }

    public void setValorCriterio(String valorCriterio) {
        this.valorCriterio = valorCriterio;
    }

    public int getPuntos() {
        return puntos;
    }

    public void setPuntos(int puntos) {
        this.puntos = puntos;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
