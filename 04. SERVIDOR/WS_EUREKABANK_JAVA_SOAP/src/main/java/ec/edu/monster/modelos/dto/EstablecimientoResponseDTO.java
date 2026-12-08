package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;

/**
 * Respuesta de registrarEstablecimiento.
 */
public class EstablecimientoResponseDTO extends ResponseDTO {
  private EstablecimientoDTO establecimiento;

  public EstablecimientoResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public EstablecimientoDTO getEstablecimiento() {
    return establecimiento;
  }

  public void setEstablecimiento(EstablecimientoDTO establecimiento) {
    this.establecimiento = establecimiento;
  }
}
