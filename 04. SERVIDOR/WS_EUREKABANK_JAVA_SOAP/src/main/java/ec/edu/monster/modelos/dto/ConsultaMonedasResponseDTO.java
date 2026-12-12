package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
public class ConsultaMonedasResponseDTO extends ResponseDTO {
  private List<MonedaDTO> monedas = new ArrayList<>();

  public ConsultaMonedasResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public List<MonedaDTO> getMonedas() {
    return monedas;
  }

  public void setMonedas(List<MonedaDTO> monedas) {
    this.monedas = monedas;
  }
}
