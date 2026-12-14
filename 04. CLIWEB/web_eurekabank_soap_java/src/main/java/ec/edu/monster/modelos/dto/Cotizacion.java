package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.movimiento.EstadosEnum;
import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * Answer of cotizarTransferencia (ECUD3, alternative flow 11): what the destination account will
 * receive before confirming. Nothing is stored. Between currencies conversion is true and the
 * rate, its date and the credited amount are set; with the same currency conversion is false and
 * importeConvertido is the same amount. EL does not resolve record accessors: the view uses the
 * JavaBean getters.
 */
public record Cotizacion(
    EstadosEnum estado,
    String mensaje,
    boolean conversion,
    BigDecimal importe,
    String monedaOrigen,
    String monedaDestino,
    BigDecimal tasa,
    String fechaTasa,
    BigDecimal importeConvertido) {

  /** Failed quote (server error or connection problem). */
  public static Cotizacion error(EstadosEnum estado, String mensaje) {
    return new Cotizacion(estado, mensaje, false, null, null, null, null, null, null);
  }

  public boolean isOk() {
    return estado == EstadosEnum.OK;
  }

  public String getMensaje() {
    return mensaje;
  }

  public boolean isConversion() {
    return conversion;
  }

  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public String getMonedaDestino() {
    return monedaDestino;
  }

  /** Debited amount, e.g. 20.00 USD. */
  public String getImporteFormateado() {
    return Formatos.dinero(importe, monedaOrigen);
  }

  /** Credited amount, e.g. 17.25 EUR or 3,240 JPY. */
  public String getImporteConvertidoFormateado() {
    return Formatos.dinero(importeConvertido, monedaDestino);
  }

  public String getTasaFormateada() {
    return Formatos.tasa(tasa);
  }

  /** Rate date as dd/MM/yyyy. */
  public String getFechaTasaFormateada() {
    return Formatos.dia(fechaTasa);
  }
}
