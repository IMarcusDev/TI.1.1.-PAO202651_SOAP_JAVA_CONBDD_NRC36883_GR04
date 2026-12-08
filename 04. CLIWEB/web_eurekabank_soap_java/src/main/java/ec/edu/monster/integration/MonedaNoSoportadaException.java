package ec.edu.monster.integration;

/** The requested currency code is invalid or unknown to the provider (HTTP 4xx). */
public class MonedaNoSoportadaException extends TasaCambioException {
  private final String moneda;

  public MonedaNoSoportadaException(String moneda) {
    super("Moneda no soportada: " + moneda, null);
    this.moneda = moneda;
  }

  public String getMoneda() {
    return moneda;
  }
}
