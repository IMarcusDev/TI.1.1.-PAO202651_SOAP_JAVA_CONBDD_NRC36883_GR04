package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Result of converting a USD amount: informative only, never stored and never applied
 * to any balance. fecha is the date of the rate; desactualizada marks a fallback rate.
 * EL does not resolve record accessors: the view uses the JavaBean getters.
 */
public record Conversion(
    String monedaOrigen,
    String monedaDestino,
    BigDecimal tasa,
    BigDecimal importe,
    BigDecimal resultado,
    LocalDate fecha,
    boolean desactualizada) {

  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public String getMonedaDestino() {
    return monedaDestino;
  }

  public BigDecimal getTasa() {
    return tasa;
  }

  public BigDecimal getImporte() {
    return importe;
  }

  public BigDecimal getResultado() {
    return resultado;
  }

  public LocalDate getFecha() {
    return fecha;
  }

  /** Rate date as dd/MM/yyyy; empty when missing. */
  public String getFechaFormateada() {
    return fecha == null ? "" : fecha.format(FECHA);
  }

  public boolean isDesactualizada() {
    return desactualizada;
  }
}
