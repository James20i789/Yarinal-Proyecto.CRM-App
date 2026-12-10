package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;

public record EmpresaRequest(
        @NotBlank(message = "La razon social es obligatoria.")
        @Size(max = 200)
        String razonSocial,

        @Size(max = 150)
        String nombreComercial,

        @Size(min = 8, max = 20, message = "El RUC o identificador fiscal debe tener entre 8 y 20 caracteres.")
        String ruc,

        @Size(max = 80)
        String rubro,

        TamanoEmpresa tamano,

        @Size(max = 255)
        String sitioWeb,

        @Size(max = 30)
        String telefono,

        @Email(message = "Correo electronico corporativo invalido.")
        @Size(max = 150)
        String email,

        Long matrizId,

        Long propietarioId,

        CicloVidaCrm cicloVida,

        @Size(max = 2000)
        String notas,

        @Size(max = 10)
        List<@Valid DireccionItemRequest> direcciones,

        Set<Long> etiquetaIds,

        Map<@NotBlank @Size(max = 40) String, @Size(max = 500) String> propiedadesPersonalizadas
) {
}
