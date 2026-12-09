package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.agencia.EstadosEnum;
import java.util.List;

/** Answer of "listarAgenciasActivas" (public): the agencies of the map, built by AgenciaService. */
public record ListaAgenciasPublicas(EstadosEnum estado, String mensaje, List<AgenciaPublica> agencias) {

  public ListaAgenciasPublicas {
    agencias = agencias == null ? List.of() : List.copyOf(agencias);
  }

  /** Failed query (server error or connection problem): no agencies. */
  public static ListaAgenciasPublicas error(EstadosEnum estado, String mensaje) {
    return new ListaAgenciasPublicas(estado, mensaje, List.of());
  }
}
