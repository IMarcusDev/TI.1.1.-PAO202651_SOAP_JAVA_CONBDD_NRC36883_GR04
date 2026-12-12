package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * Answer of convertirMonto (ECUD10): the equivalent of the amount the user chose, calculated by
 * the server with the rate of its provider. Informative only: nothing is stored and no balance
 * changes. fechaTasa is the ISO date of the rate. EL does not resolve record accessors: the view
 * uses the JavaBean getters.
 */
public record Conversion(
    BigDecimal importe,
    String monedaOrigen,
    String monedaDestino,
    BigDecimal tasa,
    BigDecimal importeConvertido,
    String fechaTasa,
    BigDecimal saldoRestante,
    String proveedor) {

  public BigDecimal getImporte() {
    return importe;
  }

  /** Amount as a plain number, e.g. 20.00, for the "Transferir este monto" link. */
  public String getImportePlano() {
    return importe == null ? "" : importe.toPlainString();
  }

  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public String getMonedaDestino() {
    return monedaDestino;
  }

  public String getTasaFormateada() {
    return Formatos.tasa(tasa);
  }

  public String getImporteConvertidoFormateado() {
    return Formatos.monto(importeConvertido);
  }

  /** Rate date as dd/MM/yyyy. */
  public String getFechaTasaFormateada() {
    return Formatos.dia(fechaTasa);
  }

  public String getSaldoRestanteFormateado() {
    return Formatos.dinero(saldoRestante);
  }

  public String getProveedor() {
    return proveedor;
  }

  /** ECUD10 step 9, e.g. "20.00 USD = 18.48 EUR (tasa 0.92404 al 12/12/2026). Valor referencial." */
  public String getResumen() {
    return Formatos.monto(importe) + " " + monedaOrigen + " = "
        + Formatos.equivalente(importeConvertido, monedaDestino, tasa, fechaTasa) + ". Valor referencial.";
  }
}
