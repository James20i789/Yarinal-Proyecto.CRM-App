package pe.yarinal.crm.service.lead;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.EquipoMiembro;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.repository.admin.EquipoRepository;

/**
 * Asignacion automatica round-robin por equipo con bloqueo pesimista para evitar
 * asignaciones duplicadas bajo concurrencia.
 */
@Service
public class AsignacionRoundRobinService {

    private final EquipoRepository equipoRepository;

    public AsignacionRoundRobinService(EquipoRepository equipoRepository) {
        this.equipoRepository = equipoRepository;
    }

    @Transactional
    public Usuario asignarSiguienteMiembro(Long equipoId) {
        Equipo equipo = equipoRepository.findParaActualizacionById(equipoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el equipo con id " + equipoId + "."
                ));
        if (!equipo.isActivo()) {
            throw new ReglaNegocioException("El equipo '" + equipo.getNombre() + "' esta inactivo.");
        }

        List<Usuario> candidatos = equipo.getMiembros().stream()
                .filter(m -> m.getUsuario() != null && m.getUsuario().isActivo())
                .sorted(Comparator.comparingInt(EquipoMiembro::getOrden)
                        .thenComparing(m -> m.getUsuario().getId()))
                .map(EquipoMiembro::getUsuario)
                .toList();

        if (candidatos.isEmpty()) {
            throw new ReglaNegocioException(
                    "El equipo '" + equipo.getNombre() + "' no tiene miembros activos para asignacion round-robin."
            );
        }

        Usuario ultimo = equipo.getUltimoAsignado();
        Usuario elegido = candidatos.getFirst();
        if (ultimo != null) {
            for (int i = 0; i < candidatos.size(); i++) {
                if (candidatos.get(i).getId().equals(ultimo.getId())) {
                    elegido = candidatos.get((i + 1) % candidatos.size());
                    break;
                }
            }
        }

        equipo.setUltimoAsignado(elegido);
        equipoRepository.save(equipo);
        return elegido;
    }
}
