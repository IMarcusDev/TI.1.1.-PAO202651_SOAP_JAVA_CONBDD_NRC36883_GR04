package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.IntegrationConfig;
import ec.edu.monster.integration.CachedExchangeRateProvider;
import ec.edu.monster.integration.ExchangeRateProvider;
import ec.edu.monster.integration.FrankfurterProvider;
import ec.edu.monster.integration.MonedaNoSoportadaException;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.TasaCambio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Converts a USD amount to another currency with the external rates API.
 * Informative only: nothing is stored and no balance is changed.
 */
public class ConversionService {
  /** Target currencies offered on screen (all confirmed against Frankfurter). */
  public static final List<String> MONEDAS = List.of("EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY");

  /** Display name of each offered currency, shown in parentheses next to its code. */
  private static final Map<String, String> NOMBRES = Map.of(
      "EUR", "Euro", "GBP", "Libra esterlina", "JPY", "Yen japonés", "CAD", "Dólar canadiense",
      "MXN", "Peso mexicano", "BRL", "Real brasileño", "CHF", "Franco suizo", "CNY", "Yuan chino");

  // One cache for the whole application, shared by every ConversionService
  private static final ExchangeRateProvider DEFAULT_PROVIDER = new CachedExchangeRateProvider(
      new FrankfurterProvider(), IntegrationConfig.getCacheTtl(), Clock.systemUTC());

  private final ExchangeRateProvider provider;

  public ConversionService() {
    this(DEFAULT_PROVIDER);
  }

  public ConversionService(ExchangeRateProvider provider) {
    this.provider = provider;
  }

  public List<String> getMonedas() {
    return MONEDAS;
  }

  /** Selector label: the code with the currency name in parentheses, e.g. "EUR (Euro)". */
  public static String etiqueta(String codigo) {
    String nombre = NOMBRES.get(codigo);
    return nombre == null ? codigo : codigo + " (" + nombre + ")";
  }

  /** Labels by currency code, for the view. */
  public Map<String, String> getEtiquetasMonedas() {
    Map<String, String> etiquetas = new java.util.LinkedHashMap<>();
    MONEDAS.forEach(m -> etiquetas.put(m, etiqueta(m)));
    return etiquetas;
  }

  /**
   * importeUsd x rate, rounded HALF_EVEN to 2 decimals.
   *
   * @throws IllegalArgumentException missing/negative amount or missing currency (Spanish message)
   * @throws MonedaNoSoportadaException currency outside MONEDAS or rejected by the provider
   * @throws ec.edu.monster.integration.ServicioNoDisponibleException no rate available
   */
  public Conversion convertir(BigDecimal importeUsd, String monedaDestino) {
    if (importeUsd == null) {
      throw new IllegalArgumentException("Ingrese el importe a convertir");
    }
    if (importeUsd.signum() < 0) {
      throw new IllegalArgumentException("El importe no puede ser negativo");
    }
    if (monedaDestino == null || monedaDestino.isBlank()) {
      throw new IllegalArgumentException("Seleccione la moneda de destino");
    }
    String moneda = monedaDestino.trim().toUpperCase(Locale.ROOT);
    if (!MONEDAS.contains(moneda)) {
      throw new MonedaNoSoportadaException(moneda);
    }
    TasaCambio tasa = provider.obtenerTasa(moneda);
    BigDecimal resultado = importeUsd.multiply(tasa.getTasa()).setScale(2, RoundingMode.HALF_EVEN);
    return new Conversion(ExchangeRateProvider.MONEDA_BASE, moneda, tasa.getTasa(), importeUsd,
        resultado, tasa.getFecha(), tasa.isDesactualizada());
  }
}
