package pe.yarinal.crm.service.crm;

import java.util.Locale;
import org.springframework.security.access.AccessDeniedException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;

public final class NormalizacionCrmUtils {

    private NormalizacionCrmUtils() {
    }

    public static String normalizarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new SolicitudInvalidaException("El correo electronico no puede estar vacio.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizarTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) {
            throw new SolicitudInvalidaException("El numero telefonico no puede estar vacio.");
        }
        String podado = telefono.trim();
        boolean tienePrefijoMas = podado.startsWith("+");
        String soloDigitos = podado.replaceAll("[^0-9]", "");
        if (soloDigitos.length() < 6 || soloDigitos.length() > 20) {
            throw new SolicitudInvalidaException(
                    "El telefono '" + telefono + "' debe contener entre 6 y 20 digitos."
            );
        }
        return tienePrefijoMas ? "+" + soloDigitos : soloDigitos;
    }

    public static String limpiarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public static Long obtenerPropietarioRestringidoActual() {
        UsuarioPrincipal principal = SecurityUtils.obtenerPrincipalActual().orElse(null);
        if (principal == null) {
            return null;
        }
        if (principal.tieneRol("VENDEDOR")
                && !principal.tieneRol("ADMIN")
                && !principal.tieneRol("GERENTE_VENTAS")) {
            return principal.id();
        }
        return null;
    }

    public static void verificarAccesoPropietario(Long propietarioRegistroId) {
        Long restringido = obtenerPropietarioRestringidoActual();
        if (restringido != null && !restringido.equals(propietarioRegistroId)) {
            throw new AccessDeniedException("Solo puede acceder o modificar registros de su propia cartera.");
        }
    }

    public static String escaparCeldaCsv(Object valor) {
        if (valor == null) {
            return "";
        }
        String texto = valor.toString();
        if (!texto.isEmpty()) {
            char inicial = texto.charAt(0);
            if (inicial == '=' || inicial == '+' || inicial == '-' || inicial == '@'
                    || inicial == '\t' || inicial == '\r') {
                texto = "'" + texto;
            }
        }
        boolean requiereComillas = texto.contains(",")
                || texto.contains("\"")
                || texto.contains("\n")
                || texto.contains("\r");
        if (requiereComillas) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
