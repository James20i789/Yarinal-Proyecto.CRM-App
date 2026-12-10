package pe.yarinal.crm.entity.crm;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ContactoEmpresaId implements Serializable {

    @Column(name = "contacto_id", nullable = false)
    private Long contactoId;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    public ContactoEmpresaId() {
    }

    public ContactoEmpresaId(Long contactoId, Long empresaId) {
        this.contactoId = contactoId;
        this.empresaId = empresaId;
    }

    public Long getContactoId() {
        return contactoId;
    }

    public void setContactoId(Long contactoId) {
        this.contactoId = contactoId;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public void setEmpresaId(Long empresaId) {
        this.empresaId = empresaId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ContactoEmpresaId other)) {
            return false;
        }
        return Objects.equals(contactoId, other.contactoId) && Objects.equals(empresaId, other.empresaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contactoId, empresaId);
    }
}
