package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.pagoqr.EstadosEnum;

/**
 * Answer of "consultarQr": only the public data of the merchant behind a QR code, shown to
 * the Cliente before confirming the payment. Built by PagoQrService; getters for EL.
 */
public record ConsultaQr(EstadosEnum estado, String mensaje, Comercio comercio) {

  /** Failed query (unknown, inactive or expired code, connection problem): no merchant. */
  public static ConsultaQr error(EstadosEnum estado, String mensaje) {
    return new ConsultaQr(estado, mensaje, null);
  }

  public Comercio getComercio() {
    return comercio;
  }

  /** Public data of the merchant: no account, no balance. */
  public record Comercio(String nombre, String ruc, String direccion, String contenidoQr) {

    public String getNombre() {
      return nombre;
    }

    public String getRuc() {
      return ruc;
    }

    public String getDireccion() {
      return direccion;
    }

    public String getContenidoQr() {
      return contenidoQr;
    }
  }
}
