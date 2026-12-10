package pe.yarinal.crm.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.ConsentimientoResponse;
import pe.yarinal.crm.dto.crm.response.ContactoEmpresaVinculoResponse;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.DireccionResponse;
import pe.yarinal.crm.dto.crm.response.EmailContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaContactoVinculoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResumenResponse;
import pe.yarinal.crm.dto.crm.response.EtiquetaResponse;
import pe.yarinal.crm.dto.crm.response.PropiedadDefResponse;
import pe.yarinal.crm.dto.crm.response.SegmentoResponse;
import pe.yarinal.crm.dto.crm.response.TelefonoContactoResponse;
import pe.yarinal.crm.dto.crm.response.VistaGuardadaResponse;
import pe.yarinal.crm.entity.crm.Actividad;
import pe.yarinal.crm.entity.crm.Consentimiento;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.ContactoEmail;
import pe.yarinal.crm.entity.crm.ContactoEmpresa;
import pe.yarinal.crm.entity.crm.ContactoTelefono;
import pe.yarinal.crm.entity.crm.Direccion;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.Etiqueta;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.crm.Segmento;
import pe.yarinal.crm.entity.crm.VistaGuardada;

@Mapper
public interface CrmMapper {

    EtiquetaResponse toEtiquetaResponse(Etiqueta etiqueta);

    PropiedadDefResponse toPropiedadDefResponse(PropiedadDef propiedadDef);

    EmailContactoResponse toEmailResponse(ContactoEmail email);

    TelefonoContactoResponse toTelefonoResponse(ContactoTelefono telefono);

    DireccionResponse toDireccionResponse(Direccion direccion);

    @Mapping(target = "empresaId", source = "empresa.id")
    @Mapping(target = "empresaRazonSocial", source = "empresa.razonSocial")
    @Mapping(target = "empresaRuc", source = "empresa.ruc")
    ContactoEmpresaVinculoResponse toContactoEmpresaResponse(ContactoEmpresa vinculo);

    @Mapping(target = "contactoId", source = "contacto.id")
    @Mapping(target = "nombreCompleto", expression = "java(vinculo.getContacto().getNombreCompleto())")
    @Mapping(target = "cargo", source = "contacto.cargo")
    @Mapping(target = "emailPrincipal", expression = "java(extraerEmailPrincipal(vinculo.getContacto().getEmails()))")
    EmpresaContactoVinculoResponse toEmpresaContactoResponse(ContactoEmpresa vinculo);

    EmpresaResumenResponse toEmpresaResumenResponse(Empresa empresa);

    @Mapping(target = "nombreCompleto", expression = "java(contacto.getNombreCompleto())")
    @Mapping(target = "propietarioId", source = "contacto.propietario.id")
    @Mapping(target = "propietarioNombre", source = "contacto.propietario.nombreCompleto")
    @Mapping(target = "emailPrincipal", expression = "java(extraerEmailPrincipal(contacto.getEmails()))")
    @Mapping(target = "telefonoPrincipal", expression = "java(extraerTelefonoPrincipal(contacto.getTelefonos()))")
    @Mapping(target = "empresas", expression = "java(mapearEmpresasDeContacto(contacto.getEmpresas()))")
    @Mapping(target = "etiquetas", expression = "java(mapearEtiquetasOrdenadas(contacto.getEtiquetas()))")
    @Mapping(target = "propiedadesPersonalizadas", source = "propiedades")
    ContactoResponse toContactoResponse(Contacto contacto, Map<String, String> propiedades);

    @Mapping(target = "matrizId", source = "empresa.matriz.id")
    @Mapping(target = "matrizRazonSocial", source = "empresa.matriz.razonSocial")
    @Mapping(target = "propietarioId", source = "empresa.propietario.id")
    @Mapping(target = "propietarioNombre", source = "empresa.propietario.nombreCompleto")
    @Mapping(target = "etiquetas", expression = "java(mapearEtiquetasOrdenadas(empresa.getEtiquetas()))")
    @Mapping(target = "propiedadesPersonalizadas", source = "propiedades")
    EmpresaResponse toEmpresaResponse(Empresa empresa, Map<String, String> propiedades);

    ConsentimientoResponse toConsentimientoResponse(Consentimiento consentimiento);

    ActividadTimelineResponse toActividadResponse(Actividad actividad);

    @Mapping(target = "usuarioId", source = "usuario.id")
    @Mapping(target = "usuarioUsername", source = "usuario.username")
    VistaGuardadaResponse toVistaGuardadaResponse(VistaGuardada vista);

    SegmentoResponse toSegmentoResponse(Segmento segmento);

    default String extraerEmailPrincipal(List<ContactoEmail> emails) {
        if (emails == null || emails.isEmpty()) {
            return null;
        }
        return emails.stream()
                .filter(ContactoEmail::isPrincipal)
                .map(ContactoEmail::getEmail)
                .findFirst()
                .orElseGet(() -> emails.getFirst().getEmail());
    }

    default String extraerTelefonoPrincipal(List<ContactoTelefono> telefonos) {
        if (telefonos == null || telefonos.isEmpty()) {
            return null;
        }
        return telefonos.stream()
                .filter(ContactoTelefono::isPrincipal)
                .map(ContactoTelefono::getTelefono)
                .findFirst()
                .orElseGet(() -> telefonos.getFirst().getTelefono());
    }

    default List<EtiquetaResponse> mapearEtiquetasOrdenadas(Set<Etiqueta> etiquetas) {
        if (etiquetas == null || etiquetas.isEmpty()) {
            return List.of();
        }
        return etiquetas.stream()
                .sorted(Comparator.comparing(Etiqueta::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(this::toEtiquetaResponse)
                .toList();
    }

    default List<ContactoEmpresaVinculoResponse> mapearEmpresasDeContacto(Set<ContactoEmpresa> vinculos) {
        if (vinculos == null || vinculos.isEmpty()) {
            return List.of();
        }
        return vinculos.stream()
                .sorted(Comparator.comparing(ContactoEmpresa::isPrincipal).reversed()
                        .thenComparing(v -> v.getEmpresa().getRazonSocial(), String.CASE_INSENSITIVE_ORDER))
                .map(this::toContactoEmpresaResponse)
                .toList();
    }
}
