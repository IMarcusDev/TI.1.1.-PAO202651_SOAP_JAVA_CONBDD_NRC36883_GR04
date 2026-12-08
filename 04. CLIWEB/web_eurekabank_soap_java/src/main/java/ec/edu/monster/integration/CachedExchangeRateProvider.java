package ec.edu.monster.integration;

import ec.edu.monster.modelos.dto.TasaCambio;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps each rate for a TTL so the external API is not called on every conversion.
 * When the provider fails, the last known (expired) rate is returned flagged as
 * desactualizada; without one, the failure reaches the caller with a clear message.
 */
public class CachedExchangeRateProvider implements ExchangeRateProvider {
  private final ExchangeRateProvider delegate;
  private final Duration ttl;
  private final Clock clock;
  // Shared by every request (the provider is a singleton): must be thread-safe
  private final Map<String, Entrada> cache = new ConcurrentHashMap<>();

  private record Entrada(TasaCambio tasa, Instant obtenida) {
  }

  public CachedExchangeRateProvider(ExchangeRateProvider delegate, Duration ttl, Clock clock) {
    this.delegate = delegate;
    this.ttl = ttl;
    this.clock = clock;
  }

  @Override
  public TasaCambio obtenerTasa(String monedaDestino) {
    String clave = monedaDestino == null ? "" : monedaDestino.trim().toUpperCase(Locale.ROOT);
    Instant ahora = clock.instant();
    Entrada entrada = cache.get(clave);
    if (entrada != null && ahora.isBefore(entrada.obtenida().plus(ttl))) {
      return entrada.tasa();
    }
    try {
      TasaCambio tasa = delegate.obtenerTasa(clave);
      cache.put(clave, new Entrada(tasa, ahora));
      return tasa;
    } catch (ServicioNoDisponibleException e) {
      if (entrada != null) {
        return entrada.tasa().comoDesactualizada();
      }
      throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
    }
  }
}
