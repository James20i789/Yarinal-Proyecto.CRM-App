package pe.yarinal.crm.service.admin;

import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.response.ParametroSistemaResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.mapper.ParametroSistemaMapper;
import pe.yarinal.crm.repository.admin.ParametroSistemaRepository;
import pe.yarinal.crm.service.common.PaginacionUtils;

@Service
public class ParametroSistemaService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "clave", "tipo")
    );

    private final ParametroSistemaRepository repository;
    private final ParametroSistemaMapper mapper;

    public ParametroSistemaService(
            ParametroSistemaRepository repository,
            ParametroSistemaMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<ParametroSistemaResponse> listar(int page, int size, String sort) {
        return listar(PaginacionUtils.crearPageable(page, size, sort, CAMPOS_ORDEN, "clave", Sort.Direction.ASC));
    }

    @Transactional(readOnly = true)
    public PageResponse<ParametroSistemaResponse> listar(Pageable pageable) {
        Page<ParametroSistemaResponse> pagina = repository.findAll(pageable).map(mapper::toResponse);
        return PageResponse.from(pagina);
    }

    @Transactional(readOnly = true)
    public ParametroSistemaResponse obtenerPorClave(String clave) {
        return repository.findByClave(clave)
                .map(mapper::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el parametro de sistema con clave '" + clave + "'."
                ));
    }
}
