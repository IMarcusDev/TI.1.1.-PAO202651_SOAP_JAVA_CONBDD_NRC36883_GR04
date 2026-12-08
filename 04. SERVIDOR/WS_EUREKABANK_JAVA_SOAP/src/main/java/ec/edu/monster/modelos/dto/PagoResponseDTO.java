package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;

/**
 * Respuesta de pagarQr, consultarPago y anularPago: el comprobante.
 */
public class PagoResponseDTO extends ResponseDTO {
  private PagoDTO pago;

  public PagoResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public PagoDTO getPago() {
    return pago;
  }

  public void setPago(PagoDTO pago) {
    this.pago = pago;
  }
}
