package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;

public record ContactoRequest(
        @NotBlank(message = "Los nombres del contacto son obligatorios.")
        @Size(max = 100)
        String nombres,

        @NotBlank(message = "Los apellidos del contacto son obligatorios.")
        @Size(max = 100)
        String apellidos,

        TipoDocumentoIdentidad tipoDoc,

        @Size(max = 30)
        String numDoc,

        @Size(max = 100)
        String cargo,

        @Past(message = "La fecha de nacimiento debe ser una fecha pasada.")
        LocalDate fechaNacimiento,

        CanalPreferido canalPreferido,

        CicloVidaCrm cicloVida,

        Long propietarioId,

        @Size(max = 2000)
        String notas,

        @Size(max = 10)
        List<@Valid EmailContactoItemRequest> emails,

        @Size(max = 10)
        List<@Valid TelefonoContactoItemRequest> telefonos,

        @Size(max = 10)
        List<@Valid DireccionItemRequest> direcciones,

        @Size(max = 20)
        List<@Valid ContactoEmpresaItemRequest> empresas,

        Set<Long> etiquetaIds,

        Map<@NotBlank @Size(max = 40) String, @Size(max = 500) String> propiedadesPersonalizadas
) {
}
