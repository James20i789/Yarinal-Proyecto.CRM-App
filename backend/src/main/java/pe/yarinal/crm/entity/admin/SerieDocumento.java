package pe.yarinal.crm.entity.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.yarinal.crm.entity.base.EntidadAuditable;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;

@Entity
@Table(name = "serie_documento")
public class SerieDocumento extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 20)
    private TipoDocumentoSerie tipoDocumento;

    @Column(name = "serie", nullable = false, length = 10)
    private String serie;

    @Column(name = "correlativo_actual", nullable = false)
    private int correlativoActual = 0;

    @Column(name = "longitud_correlativo", nullable = false)
    private int longitudCorrelativo = 6;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public String formatearCorrelativo(int correlativo) {
        String formato = "%0" + longitudCorrelativo + "d";
        return serie + "-" + String.format(formato, correlativo);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TipoDocumentoSerie getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(TipoDocumentoSerie tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public int getCorrelativoActual() {
        return correlativoActual;
    }

    public void setCorrelativoActual(int correlativoActual) {
        this.correlativoActual = correlativoActual;
    }

    public int getLongitudCorrelativo() {
        return longitudCorrelativo;
    }

    public void setLongitudCorrelativo(int longitudCorrelativo) {
        this.longitudCorrelativo = longitudCorrelativo;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
