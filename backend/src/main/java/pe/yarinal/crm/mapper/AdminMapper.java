package pe.yarinal.crm.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import pe.yarinal.crm.dto.admin.response.AuditoriaResponse;
import pe.yarinal.crm.dto.admin.response.ConfiguracionEmpresaResponse;
import pe.yarinal.crm.dto.admin.response.EquipoMiembroResponse;
import pe.yarinal.crm.dto.admin.response.EquipoResponse;
import pe.yarinal.crm.dto.admin.response.ImpuestoResponse;
import pe.yarinal.crm.dto.admin.response.PermisoResponse;
import pe.yarinal.crm.dto.admin.response.RolResponse;
import pe.yarinal.crm.dto.admin.response.SerieDocumentoResponse;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.entity.admin.Auditoria;
import pe.yarinal.crm.entity.admin.ConfiguracionEmpresa;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.EquipoMiembro;
import pe.yarinal.crm.entity.admin.Impuesto;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.SerieDocumento;
import pe.yarinal.crm.entity.admin.Usuario;

@Mapper
public interface AdminMapper {

    PermisoResponse toPermisoResponse(Permiso permiso);

    @Mapping(target = "permisos", expression = "java(mapearCodigosPermiso(rol.getPermisos()))")
    RolResponse toRolResponse(Rol rol);

    @Mapping(target = "roles", expression = "java(mapearCodigosRol(usuario.getRoles()))")
    UsuarioResponse toUsuarioResponse(Usuario usuario);

    @Mapping(target = "usuarioId", source = "usuario.id")
    @Mapping(target = "username", source = "usuario.username")
    @Mapping(target = "nombreCompleto", source = "usuario.nombreCompleto")
    EquipoMiembroResponse toEquipoMiembroResponse(EquipoMiembro miembro);

    @Mapping(target = "ultimoAsignadoId", source = "ultimoAsignado.id")
    @Mapping(target = "miembros", expression = "java(mapearMiembrosOrdenados(equipo.getMiembros()))")
    EquipoResponse toEquipoResponse(Equipo equipo);

    AuditoriaResponse toAuditoriaResponse(Auditoria auditoria);

    ImpuestoResponse toImpuestoResponse(Impuesto impuesto);

    ConfiguracionEmpresaResponse toConfiguracionResponse(ConfiguracionEmpresa configuracion);

    @Mapping(
            target = "proximoEjemplo",
            expression = "java(serie.formatearCorrelativo(serie.getCorrelativoActual() + 1))"
    )
    SerieDocumentoResponse toSerieResponse(SerieDocumento serie);

    default List<String> mapearCodigosPermiso(Set<Permiso> permisos) {
        if (permisos == null || permisos.isEmpty()) {
            return List.of();
        }
        return permisos.stream()
                .map(Permiso::getCodigo)
                .sorted()
                .toList();
    }

    default List<String> mapearCodigosRol(Set<Rol> roles) {
        if (roles == null || roles.isEmpty()) {
            return List.of();
        }
        return roles.stream()
                .map(Rol::getCodigo)
                .sorted()
                .toList();
    }

    default List<EquipoMiembroResponse> mapearMiembrosOrdenados(Set<EquipoMiembro> miembros) {
        if (miembros == null || miembros.isEmpty()) {
            return List.of();
        }
        return miembros.stream()
                .sorted(Comparator.comparingInt(EquipoMiembro::getOrden)
                        .thenComparing(m -> m.getId().getUsuarioId()))
                .map(this::toEquipoMiembroResponse)
                .toList();
    }
}
