package pe.yarinal.crm.service.common;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.entity.admin.SerieDocumento;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.repository.admin.SerieDocumentoRepository;

@Service
public class NumeracionDocumentoService {

    private final SerieDocumentoRepository serieDocumentoRepository;

    public NumeracionDocumentoService(SerieDocumentoRepository serieDocumentoRepository) {
        this.serieDocumentoRepository = serieDocumentoRepository;
    }

    @Transactional
    public NumeroEmitido siguienteNumero(TipoDocumentoSerie tipoDocumento, String serie) {
        SerieDocumento serieEntidad = serieDocumentoRepository
                .bloquearSerieActiva(tipoDocumento, serie.trim().toUpperCase())
                .orElseThrow(() -> new ConflictoNegocioException(
                        "No existe una serie activa '" + serie + "' para el tipo de documento " + tipoDocumento + "."
                ));

        int siguiente = serieEntidad.getCorrelativoActual() + 1;
        serieEntidad.setCorrelativoActual(siguiente);
        serieDocumentoRepository.save(serieEntidad);

        return new NumeroEmitido(
                serieEntidad.getSerie(),
                siguiente,
                serieEntidad.formatearCorrelativo(siguiente)
        );
    }

    public record NumeroEmitido(String serie, int correlativo, String codigoFormateado) {
    }
}
