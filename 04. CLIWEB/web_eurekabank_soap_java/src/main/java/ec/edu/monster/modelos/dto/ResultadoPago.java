package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.pagoqr.EstadosEnum;

/** Answer of "pagarQr", "consultarPago" and "anularPago": one payment, built by PagoQrService. */
public record ResultadoPago(EstadosEnum estado, String mensaje, Pago pago) {

  /** Failed operation (server error or connection problem): no payment. */
  public static ResultadoPago error(EstadosEnum estado, String mensaje) {
    return new ResultadoPago(estado, mensaje, null);
  }

  public Pago getPago() {
    return pago;
  }
}
