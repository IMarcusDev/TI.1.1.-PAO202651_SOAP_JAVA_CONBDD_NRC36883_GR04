package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.conversion.EstadosEnum;

// revisado y aprobado por Marcos Escobar
/** Answer of convertirMonto: the conversion, or the server message when it failed. */
public record ResultadoConversion(EstadosEnum estado, String mensaje, Conversion conversion) {

  /** Failed conversion (server error or connection problem): no data. */
  public static ResultadoConversion error(EstadosEnum estado, String mensaje) {
    return new ResultadoConversion(estado, mensaje, null);
  }

  public boolean isOk() {
    return estado == EstadosEnum.OK;
  }

  public Conversion getConversion() {
    return conversion;
  }

  public String getMensaje() {
    return mensaje;
  }
}
