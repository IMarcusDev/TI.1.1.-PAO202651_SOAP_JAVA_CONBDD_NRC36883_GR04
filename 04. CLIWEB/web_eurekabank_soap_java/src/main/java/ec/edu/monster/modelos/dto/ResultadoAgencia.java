package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.agencia.EstadosEnum;

/** Answer of "registrarAgencia" and "cambiarEstadoAgencia": the agency as it was saved. */
public record ResultadoAgencia(EstadosEnum estado, String mensaje, Agencia agencia) {

  /** Failed operation (server error or connection problem): no agency. */
  public static ResultadoAgencia error(EstadosEnum estado, String mensaje) {
    return new ResultadoAgencia(estado, mensaje, null);
  }

  public Agencia getAgencia() {
    return agencia;
  }
}
