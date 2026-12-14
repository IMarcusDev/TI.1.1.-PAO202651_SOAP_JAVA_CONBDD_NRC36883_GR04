package ec.edu.monster.servicios;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// revisado y aprobado por Marcos Escobar
/**
 * Consulta GET https://api.frankfurter.dev/v2/rate/{origen}/{destino} (ECUD11, paso 3) con un
 * tiempo máximo de 5 segundos y un solo intento. Lee los campos rate y date de la
 * respuesta JSON. No guarda nada: la caché está en CachedExchangeRateProvider.
 */
public class FrankfurterProvider implements ExchangeRateProvider {
  public static final String URL_BASE = "https://api.frankfurter.dev/v2";
  public static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(5);

  // Código ISO 4217: también evita que llegue cualquier otra cosa a la URL.
  private static final Pattern CODIGO = Pattern.compile("[A-Z]{3}");
  private static final Pattern RATE = Pattern.compile("\"rate\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][-+]?[0-9]+)?)");
  private static final Pattern DATE = Pattern.compile("\"date\"\\s*:\\s*\"([0-9]{4}-[0-9]{2}-[0-9]{2})\"");

  private final String urlBase;
  private final Duration tiempoMaximo;
  private final HttpClient cliente;

  public FrankfurterProvider() {
    this(URL_BASE, TIEMPO_MAXIMO);
  }

  public FrankfurterProvider(String urlBase, Duration tiempoMaximo) {
    this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
    this.tiempoMaximo = tiempoMaximo;
    this.cliente = HttpClient.newBuilder().connectTimeout(tiempoMaximo).build();
  }

  // revisado y aprobado por Marcos Escobar: tasa por par (mantenimiento multimoneda).
  @Override
  public TasaCambio obtenerTasa(String origen, String destino) throws Exception {
    String desde = origen == null ? "" : origen.trim().toUpperCase(Locale.ROOT);
    String hacia = destino == null ? "" : destino.trim().toUpperCase(Locale.ROOT);
    if (!CODIGO.matcher(desde).matches() || !CODIGO.matcher(hacia).matches())
      throw new Exception(MONEDA_NO_ADMITIDA);

    HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlBase + "/rate/" + desde + "/" + hacia))
      .timeout(tiempoMaximo)
      .header("Accept", "application/json")
      .GET()
      .build();

    HttpResponse<String> respuesta;
    try {
      respuesta = cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
    } catch (IOException e) {
      // Incluye el tiempo máximo agotado (HttpTimeoutException).
      throw new Exception(TASA_NO_DISPONIBLE, e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new Exception(TASA_NO_DISPONIBLE, e);
    }

    // Frankfurter responde 404 o 422 cuando no reconoce la moneda (ECUD11, alterno 3).
    if (respuesta.statusCode() == 404 || respuesta.statusCode() == 422)
      throw new Exception(MONEDA_NO_ADMITIDA);
    if (respuesta.statusCode() != 200)
      throw new Exception(TASA_NO_DISPONIBLE);

    return leer(respuesta.body(), desde, hacia);
  }

  /** Lee rate y date; una tasa ausente, no numérica o no positiva no se usa. */
  static TasaCambio leer(String cuerpo, String origen, String destino) throws Exception {
    Matcher rate = RATE.matcher(cuerpo == null ? "" : cuerpo);
    Matcher date = DATE.matcher(cuerpo == null ? "" : cuerpo);
    if (!rate.find() || !date.find())
      throw new Exception(TASA_NO_DISPONIBLE);

    try {
      BigDecimal tasa = new BigDecimal(rate.group(1));
      if (tasa.signum() <= 0)
        throw new Exception(TASA_NO_DISPONIBLE);
      return new TasaCambio(origen, destino, tasa, LocalDate.parse(date.group(1)), PROVEEDOR);
    } catch (NumberFormatException | DateTimeParseException e) {
      throw new Exception(TASA_NO_DISPONIBLE, e);
    }
  }
}
