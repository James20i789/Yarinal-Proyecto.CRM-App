package pe.yarinal.crm.entity.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class EquipoMiembroId implements Serializable {

    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    public EquipoMiembroId() {
    }

    public EquipoMiembroId(Long equipoId, Long usuarioId) {
        this.equipoId = equipoId;
        this.usuarioId = usuarioId;
    }

    public Long getEquipoId() {
        return equipoId;
    }

    public void setEquipoId(Long equipoId) {
        this.equipoId = equipoId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EquipoMiembroId other)) {
            return false;
        }
        return Objects.equals(equipoId, other.equipoId) && Objects.equals(usuarioId, other.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(equipoId, usuarioId);
    }
}
