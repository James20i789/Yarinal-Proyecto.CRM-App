package pe.yarinal.crm.dto.auth.response;

import java.time.Instant;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Instant expiresAt,
        String refreshToken,
        UsuarioActualResponse usuario
) {
}
