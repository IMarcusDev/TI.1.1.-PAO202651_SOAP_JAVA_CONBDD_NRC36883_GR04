package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Exchange rate monedaBase -> monedaDestino published on fecha by the rates provider.
 * desactualizada is true when the provider failed and an expired cached rate is used instead.
 * EL does not resolve record accessors: the view uses the JavaBean getters.
 */
public record TasaCambio(
    String monedaBase, String monedaDestino, BigDecimal tasa, LocalDate fecha, boolean desactualizada) {

  /** Same rate, flagged as stale (fallback when the provider does not answer). */
  public TasaCambio comoDesactualizada() {
    return new TasaCambio(monedaBase, monedaDestino, tasa, fecha, true);
  }

  public String getMonedaBase() {
    return monedaBase;
  }

  public String getMonedaDestino() {
    return monedaDestino;
  }

  public BigDecimal getTasa() {
    return tasa;
  }

  public LocalDate getFecha() {
    return fecha;
  }

  public boolean isDesactualizada() {
    return desactualizada;
  }
}
