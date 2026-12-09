package ec.edu.monster.integration;

import ec.edu.monster.modelos.dto.TasaCambio;

/**
 * Source of USD exchange rates. Frankfurter is one implementation; other providers
 * can be added by implementing this interface.
 */
public interface ExchangeRateProvider {
  /** Base currency of every rate: the bank works only in dollars. */
  String MONEDA_BASE = "USD";

  String SERVICIO_NO_DISPONIBLE =
      "El servicio de tasas de cambio no está disponible, intente más tarde";

  /**
   * Rate USD -> monedaDestino (ISO 4217 code, e.g. EUR).
   *
   * @throws MonedaNoSoportadaException the provider does not know the currency
   * @throws ServicioNoDisponibleException the provider did not answer (timeout, network, 5xx)
   */
  TasaCambio obtenerTasa(String monedaDestino);
}
