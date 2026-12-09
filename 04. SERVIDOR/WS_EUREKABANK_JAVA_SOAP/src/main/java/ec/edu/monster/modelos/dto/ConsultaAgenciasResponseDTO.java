package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.util.ArrayList;
import java.util.List;

/**
 * Respuesta de listarAgencias (empleado): todas las agencias con sus datos administrativos.
 */
public class ConsultaAgenciasResponseDTO extends ResponseDTO {
  private List<AgenciaDTO> agencias = new ArrayList<>();

  public ConsultaAgenciasResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public List<AgenciaDTO> getAgencias() {
    return agencias;
  }

  public void setAgencias(List<AgenciaDTO> agencias) {
    this.agencias = agencias;
  }
}
