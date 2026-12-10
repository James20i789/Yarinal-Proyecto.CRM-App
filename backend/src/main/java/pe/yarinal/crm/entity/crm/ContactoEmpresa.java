package pe.yarinal.crm.entity.crm;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "contacto_empresa")
public class ContactoEmpresa {

    @EmbeddedId
    private ContactoEmpresaId id = new ContactoEmpresaId();

    @MapsId("contactoId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contacto_id", nullable = false)
    private Contacto contacto;

    @MapsId("empresaId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "rol", nullable = false, length = 60)
    private String rol;

    @Column(name = "principal", nullable = false)
    private boolean principal = false;

    @Column(name = "fecha_vinculo", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant fechaVinculo = Instant.now();

    public ContactoEmpresaId getId() {
        return id;
    }

    public void setId(ContactoEmpresaId id) {
        this.id = id;
    }

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
        if (contacto != null && contacto.getId() != null) {
            this.id.setContactoId(contacto.getId());
        }
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        if (empresa != null && empresa.getId() != null) {
            this.id.setEmpresaId(empresa.getId());
        }
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean isPrincipal() {
        return principal;
    }

    public void setPrincipal(boolean principal) {
        this.principal = principal;
    }

    public Instant getFechaVinculo() {
        return fechaVinculo;
    }

    public void setFechaVinculo(Instant fechaVinculo) {
        this.fechaVinculo = fechaVinculo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ContactoEmpresa other)) {
            return false;
        }
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
