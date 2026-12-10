package pe.yarinal.crm.dto.auth.request;

import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
        @Size(max = 256, message = "El refresh token excede la longitud permitida.")
        String refreshToken
) {
}
