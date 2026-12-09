package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;

/**
 * Respuesta de consultarQr: solo los datos públicos del comercio.
 */
public class ConsultaQrResponseDTO extends ResponseDTO {
  private ComercioDTO comercio;

  public ConsultaQrResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public ComercioDTO getComercio() {
    return comercio;
  }

  public void setComercio(ComercioDTO comercio) {
    this.comercio = comercio;
  }
}
