package pe.yarinal.crm.service.filtro;

public record CampoFiltrableConfig(
        String rutaJpa,
        TipoCampoFiltro tipo,
        Class<? extends Enum<?>> tipoEnum
) {

    public static CampoFiltrableConfig de(String rutaJpa, TipoCampoFiltro tipo) {
        return new CampoFiltrableConfig(rutaJpa, tipo, null);
    }

    public static CampoFiltrableConfig deEnum(String rutaJpa, Class<? extends Enum<?>> tipoEnum) {
        return new CampoFiltrableConfig(rutaJpa, TipoCampoFiltro.ENUM, tipoEnum);
    }
}
