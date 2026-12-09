package pe.yarinal.crm.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import pe.yarinal.crm.dto.admin.response.ParametroSistemaResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.ParametroSistema;
import pe.yarinal.crm.entity.enums.TipoParametro;

class ParametroSistemaMapperTest {

    private final ParametroSistemaMapper mapper = Mappers.getMapper(ParametroSistemaMapper.class);

    @Test
    void debeMapearEntidadADtoYConstruirPageResponseUniforme() {
        ParametroSistema entidad = new ParametroSistema();
        entidad.setId(1L);
        entidad.setClave("sistema.moneda_base");
        entidad.setValor("PEN");
        entidad.setTipo(TipoParametro.TEXTO);
        entidad.setDescripcion("Moneda predeterminada");

        ParametroSistemaResponse dto = mapper.toResponse(entidad);
        PageResponse<ParametroSistemaResponse> pagina = PageResponse.from(
                new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1)
        );

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.clave()).isEqualTo("sistema.moneda_base");
        assertThat(dto.valor()).isEqualTo("PEN");
        assertThat(dto.tipo()).isEqualTo(TipoParametro.TEXTO);
        assertThat(pagina.totalElements()).isEqualTo(1);
        assertThat(pagina.first()).isTrue();
        assertThat(pagina.last()).isTrue();
    }
}
