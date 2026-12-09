package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.pagoqr.EstadosEnum;

/** Answer of "registrarEstablecimiento": the new merchant and its QR, built by PagoQrService. */
public record RegistroEstablecimiento(EstadosEnum estado, String mensaje, Establecimiento establecimiento) {

  /** Failed registration (server error or connection problem): no merchant. */
  public static RegistroEstablecimiento error(EstadosEnum estado, String mensaje) {
    return new RegistroEstablecimiento(estado, mensaje, null);
  }

  public Establecimiento getEstablecimiento() {
    return establecimiento;
  }
}
