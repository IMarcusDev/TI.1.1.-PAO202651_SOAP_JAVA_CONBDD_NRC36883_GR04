package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;

/**
 * Respuesta de registrarAgencia y cambiarEstadoAgencia.
 */
public class AgenciaResponseDTO extends ResponseDTO {
  private AgenciaDTO agencia;

  public AgenciaResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public AgenciaDTO getAgencia() {
    return agencia;
  }

  public void setAgencia(AgenciaDTO agencia) {
    this.agencia = agencia;
  }
}
