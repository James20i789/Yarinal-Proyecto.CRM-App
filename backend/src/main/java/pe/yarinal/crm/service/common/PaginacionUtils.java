package pe.yarinal.crm.service.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import pe.yarinal.crm.exception.SolicitudInvalidaException;

public final class PaginacionUtils {

    public static final int MAX_TAMANO_PAGINA = 100;

    private PaginacionUtils() {
    }

    public static Pageable crearPageable(
            int page,
            int size,
            String sortParam,
            Map<String, String> camposPermitidos,
            String campoDefecto,
            Sort.Direction direccionDefecto
    ) {
        if (page < 0) {
            throw new SolicitudInvalidaException("El numero de pagina no puede ser negativo.");
        }
        if (size < 1 || size > MAX_TAMANO_PAGINA) {
            throw new SolicitudInvalidaException(
                    "El tamano de pagina debe estar entre 1 y " + MAX_TAMANO_PAGINA + "."
            );
        }

        if (sortParam == null || sortParam.isBlank()) {
            return PageRequest.of(page, size, Sort.by(direccionDefecto, campoDefecto));
        }

        String[] partes = sortParam.split(",");
        String campoSolicitado = partes[0].trim();
        String propiedadEntidad = camposPermitidos.get(campoSolicitado);
        if (propiedadEntidad == null) {
            throw new SolicitudInvalidaException(
                    "Campo de ordenamiento no permitido: '" + campoSolicitado
                            + "'. Permitidos: " + camposPermitidos.keySet()
            );
        }

        Sort.Direction direccion = direccionDefecto;
        if (partes.length > 1 && !partes[1].isBlank()) {
            String dirTexto = partes[1].trim().toUpperCase();
            if ("ASC".equals(dirTexto)) {
                direccion = Sort.Direction.ASC;
            } else if ("DESC".equals(dirTexto)) {
                direccion = Sort.Direction.DESC;
            } else {
                throw new SolicitudInvalidaException("Direccion de orden invalida: '" + partes[1].trim() + "'.");
            }
        }

        List<Sort.Order> ordenes = new ArrayList<>();
        ordenes.add(new Sort.Order(direccion, propiedadEntidad));
        if (!"id".equals(propiedadEntidad) && camposPermitidos.containsValue("id")) {
            ordenes.add(new Sort.Order(Sort.Direction.ASC, "id"));
        }
        return PageRequest.of(page, size, Sort.by(ordenes));
    }

    public static Map<String, String> mapaIdentidad(Set<String> campos) {
        return campos.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(c -> c, c -> c));
    }
}
