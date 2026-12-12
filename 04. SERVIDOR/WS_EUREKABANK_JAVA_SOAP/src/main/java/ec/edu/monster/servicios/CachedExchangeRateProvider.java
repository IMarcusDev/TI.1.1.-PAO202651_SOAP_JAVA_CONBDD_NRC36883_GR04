package ec.edu.monster.servicios;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// revisado y aprobado por Marcos Escobar
/**
 * Guarda en memoria cada tasa durante 60 minutos (ECUD11, pasos 2 y 4). Si la tasa venció
 * y el proveedor falla, el error sube tal cual: nunca se usa una tasa vencida.
 */
public class CachedExchangeRateProvider implements ExchangeRateProvider {
  public static final Duration VIGENCIA = Duration.ofMinutes(60);

  private final ExchangeRateProvider proveedor;
  private final Duration vigencia;
  private final Clock reloj;
  // Lo comparten todas las peticiones: debe ser seguro entre hilos.
  private final Map<String, Entrada> cache = new ConcurrentHashMap<>();

  private record Entrada(TasaCambio tasa, Instant obtenida) {
  }

  public CachedExchangeRateProvider(ExchangeRateProvider proveedor) {
    this(proveedor, VIGENCIA, Clock.systemUTC());
  }

  public CachedExchangeRateProvider(ExchangeRateProvider proveedor, Duration vigencia, Clock reloj) {
    this.proveedor = proveedor;
    this.vigencia = vigencia;
    this.reloj = reloj;
  }

  @Override
  public TasaCambio obtenerTasa(String moneda) throws Exception {
    String clave = moneda == null ? "" : moneda.trim().toUpperCase(Locale.ROOT);
    Instant ahora = reloj.instant();

    Entrada entrada = cache.get(clave);
    if (entrada != null && ahora.isBefore(entrada.obtenida().plus(vigencia)))
      return entrada.tasa();

    cache.remove(clave);
    TasaCambio tasa = proveedor.obtenerTasa(clave);
    cache.put(clave, new Entrada(tasa, ahora));
    return tasa;
  }
}
