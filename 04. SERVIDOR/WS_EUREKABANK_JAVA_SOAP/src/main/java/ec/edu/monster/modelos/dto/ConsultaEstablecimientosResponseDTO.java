package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.util.ArrayList;
import java.util.List;

/**
 * Respuesta de listarEstablecimientos.
 */
public class ConsultaEstablecimientosResponseDTO extends ResponseDTO {
  private List<EstablecimientoDTO> establecimientos = new ArrayList<>();

  public ConsultaEstablecimientosResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public List<EstablecimientoDTO> getEstablecimientos() {
    return establecimientos;
  }

  public void setEstablecimientos(List<EstablecimientoDTO> establecimientos) {
    this.establecimientos = establecimientos;
  }
}
