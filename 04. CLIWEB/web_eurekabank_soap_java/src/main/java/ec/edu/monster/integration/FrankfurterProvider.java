package ec.edu.monster.integration;

import ec.edu.monster.config.IntegrationConfig;
import ec.edu.monster.modelos.dto.TasaCambio;
import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Rates from the Frankfurter REST API (no API key):
 * GET {baseUrl}/rate/USD/EUR -> {"date":"2026-12-08","base":"USD","quote":"EUR","rate":0.92288}.
 * An unknown currency answers HTTP 422. Timeouts, network errors and 5xx are retried once.
 */
public class FrankfurterProvider implements ExchangeRateProvider {
  // Extra attempts after the first one, only for transient failures
  private static final int REINTENTOS = 1;
  // ISO 4217 codes: also keeps anything else out of the URL
  private static final Pattern CODIGO = Pattern.compile("[A-Z]{3}");

  private final String baseUrl;
  private final Duration requestTimeout;
  private final HttpClient client;

  /** Settings from config.properties (rates.* keys, all optional). */
  public FrankfurterProvider() {
    this(IntegrationConfig.getRatesBaseUrl(), IntegrationConfig.getConnectTimeout(),
        IntegrationConfig.getRequestTimeout());
  }

  public FrankfurterProvider(String baseUrl, Duration connectTimeout, Duration requestTimeout) {
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    this.requestTimeout = requestTimeout;
    // HttpClient is thread-safe: one per provider
    this.client = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
  }

  @Override
  public TasaCambio obtenerTasa(String monedaDestino) {
    String moneda = monedaDestino == null ? "" : monedaDestino.trim().toUpperCase(Locale.ROOT);
    if (!CODIGO.matcher(moneda).matches()) {
      throw new MonedaNoSoportadaException(monedaDestino == null ? "" : monedaDestino.trim());
    }
    HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/rate/" + MONEDA_BASE + "/" + moneda))
        .timeout(requestTimeout)
        .header("Accept", "application/json")
        .GET()
        .build();

    ServicioNoDisponibleException ultimoError = null;
    for (int intento = 0; intento <= REINTENTOS; intento++) {
      try {
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status == 200) {
          return leer(response.body(), moneda);
        }
        if (status >= 400 && status < 500) {
          // The request itself is wrong: retrying cannot help
          throw new MonedaNoSoportadaException(moneda);
        }
        ultimoError = new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE);
      } catch (IOException e) {
        // Includes HttpConnectTimeoutException / HttpTimeoutException
        ultimoError = new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
      }
    }
    throw ultimoError;
  }

  // JSON answer -> TasaCambio; an unexpected shape means the service is not usable
  private static TasaCambio leer(String body, String moneda) {
    try (JsonReader reader = Json.createReader(new StringReader(body))) {
      JsonObject json = reader.readObject();
      JsonNumber rate = json.getJsonNumber("rate");
      if (rate == null) {
        throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE);
      }
      BigDecimal tasa = rate.bigDecimalValue();
      LocalDate fecha = LocalDate.parse(json.getString("date"));
      return new TasaCambio(json.getString("base", MONEDA_BASE), json.getString("quote", moneda),
          tasa, fecha, false);
    } catch (JsonException | ClassCastException | NullPointerException | DateTimeParseException e) {
      throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
    }
  }
}
