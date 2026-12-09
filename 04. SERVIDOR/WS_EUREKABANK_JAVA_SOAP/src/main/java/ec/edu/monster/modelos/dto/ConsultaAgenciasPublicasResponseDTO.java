package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.util.ArrayList;
import java.util.List;

/**
 * Respuesta de listarAgenciasActivas (mapa público): solo agencias activas con coordenadas válidas.
 */
public class ConsultaAgenciasPublicasResponseDTO extends ResponseDTO {
  private List<AgenciaPublicaDTO> agencias = new ArrayList<>();

  public ConsultaAgenciasPublicasResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public List<AgenciaPublicaDTO> getAgencias() {
    return agencias;
  }

  public void setAgencias(List<AgenciaPublicaDTO> agencias) {
    this.agencias = agencias;
  }
}
