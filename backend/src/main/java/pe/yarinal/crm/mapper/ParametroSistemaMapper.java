package pe.yarinal.crm.mapper;

import org.mapstruct.Mapper;
import pe.yarinal.crm.dto.admin.response.ParametroSistemaResponse;
import pe.yarinal.crm.entity.admin.ParametroSistema;

@Mapper
public interface ParametroSistemaMapper {

    ParametroSistemaResponse toResponse(ParametroSistema entidad);
}
