package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.agencia.EstadosEnum;
import java.util.List;

/**
 * Answer of "listarAgencias" (Empleado): every agency, active or not, built by AgenciaService.
 * Getters for EL (it does not resolve record accessors).
 */
public record ListaAgencias(EstadosEnum estado, String mensaje, List<Agencia> agencias) {

  public ListaAgencias {
    agencias = agencias == null ? List.of() : List.copyOf(agencias);
  }

  /** Failed query (server error or connection problem): no rows. */
  public static ListaAgencias error(EstadosEnum estado, String mensaje) {
    return new ListaAgencias(estado, mensaje, List.of());
  }

  public List<Agencia> getAgencias() {
    return agencias;
  }

  public boolean isSinAgencias() {
    return agencias.isEmpty();
  }
}
