package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfiguracionEmpresaRequest(
        @NotBlank(message = "El nombre comercial es obligatorio.")
        @Size(max = 150)
        String nombreComercial,

        @NotBlank(message = "La razon social es obligatoria.")
        @Size(max = 200)
        String razonSocial,

        @NotBlank(message = "El RUC o identificador fiscal es obligatorio.")
        @Size(min = 8, max = 20)
        String ruc,

        @Size(max = 255)
        String direccionFiscal,

        @Size(max = 30)
        String telefono,

        @Email(message = "Correo electronico de contacto invalido.")
        @Size(max = 150)
        String emailContacto,

        @NotBlank(message = "La moneda ISO 4217 es obligatoria.")
        @Pattern(regexp = "^[A-Z]{3}$", message = "La moneda debe ser un codigo ISO 4217 de 3 letras mayusculas (ej. PEN, USD).")
        String moneda,

        @NotBlank(message = "La zona horaria es obligatoria.")
        @Size(max = 50)
        String zonaHoraria,

        @NotNull(message = "El impuesto por defecto es obligatorio.")
        Long impuestoDefectoId,

        @Size(max = 255)
        String logoUrl
) {
}
