package ec.edu.monster.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ec.edu.monster.modelos.dto.TasaCambio;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FrankfurterProvider against a local HTTP server on a random port: no real network. */
class FrankfurterProviderTest {
  private static final String OK_JSON =
      "{\"date\":\"2026-12-08\",\"base\":\"USD\",\"quote\":\"EUR\",\"rate\":0.92288}";

  private HttpServer server;
  private ExecutorService executor;
  private final AtomicInteger calls = new AtomicInteger();
  private final List<String> paths = new ArrayList<>();
  // Answer of each call in order; the last one repeats
  private final List<Respuesta> respuestas = new ArrayList<>();

  private record Respuesta(int status, String body, long delayMs) {
  }

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    executor = Executors.newCachedThreadPool();
    server.setExecutor(executor);
    server.createContext("/", this::handle);
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
    executor.shutdownNow();
  }

  private void handle(HttpExchange exchange) throws IOException {
    int n = calls.getAndIncrement();
    synchronized (paths) {
      paths.add(exchange.getRequestURI().getPath());
    }
    Respuesta r = respuestas.get(Math.min(n, respuestas.size() - 1));
    if (r.delayMs() > 0) {
      try {
        Thread.sleep(r.delayMs());
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    byte[] body = r.body().getBytes(StandardCharsets.UTF_8);
    try {
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      exchange.sendResponseHeaders(r.status(), body.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    } catch (IOException e) {
      // The client gave up (timeout): nothing to answer
    }
  }

  private void responder(int status, String body) {
    respuestas.add(new Respuesta(status, body, 0));
  }

  private FrankfurterProvider provider() {
    String baseUrl = "http://localhost:" + server.getAddress().getPort() + "/v2";
    return new FrankfurterProvider(baseUrl, Duration.ofMillis(500), Duration.ofMillis(300));
  }

  @Test
  void parsesTheRateOfTheRequestedCurrency() {
    responder(200, OK_JSON);

    TasaCambio tasa = provider().obtenerTasa("EUR");

    assertEquals("USD", tasa.getMonedaBase());
    assertEquals("EUR", tasa.getMonedaDestino());
    assertEquals(0, new java.math.BigDecimal("0.92288").compareTo(tasa.getTasa()));
    assertEquals(LocalDate.of(2026, 12, 8), tasa.getFecha());
    assertFalse(tasa.isDesactualizada());
    assertEquals(1, calls.get());
    assertEquals(List.of("/v2/rate/USD/EUR"), paths);
  }

  @Test
  void lowerCaseCodesAreNormalized() {
    responder(200, OK_JSON);

    provider().obtenerTasa(" eur ");

    assertEquals(List.of("/v2/rate/USD/EUR"), paths);
  }

  @Test
  void http422IsUnsupportedCurrencyWithoutRetry() {
    responder(422, "{\"status\":422,\"message\":\"invalid currency: XXX\"}");

    MonedaNoSoportadaException e =
        assertThrows(MonedaNoSoportadaException.class, () -> provider().obtenerTasa("XXX"));

    assertEquals("Moneda no soportada: XXX", e.getMessage());
    assertEquals(1, calls.get());
  }

  @Test
  void malformedCodeIsRejectedWithoutCallingTheApi() {
    MonedaNoSoportadaException e =
        assertThrows(MonedaNoSoportadaException.class, () -> provider().obtenerTasa("EU/R"));

    assertEquals("Moneda no soportada: EU/R", e.getMessage());
    assertEquals(0, calls.get());
  }

  @Test
  void serverErrorIsRetriedOnceAndThenSucceeds() {
    responder(503, "down");
    responder(200, OK_JSON);

    TasaCambio tasa = provider().obtenerTasa("EUR");

    assertEquals(0, new java.math.BigDecimal("0.92288").compareTo(tasa.getTasa()));
    assertEquals(2, calls.get());
  }

  @Test
  void serverErrorTwiceIsServiceUnavailable() {
    responder(500, "boom");

    ServicioNoDisponibleException e =
        assertThrows(ServicioNoDisponibleException.class, () -> provider().obtenerTasa("EUR"));

    assertEquals(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE, e.getMessage());
    assertEquals(2, calls.get());
  }

  @Test
  void timeoutIsRetriedOnceThenServiceUnavailable() {
    respuestas.add(new Respuesta(200, OK_JSON, 1500));

    ServicioNoDisponibleException e =
        assertThrows(ServicioNoDisponibleException.class, () -> provider().obtenerTasa("EUR"));

    assertEquals(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE, e.getMessage());
    assertEquals(2, calls.get());
  }

  @Test
  void unreachableServerIsServiceUnavailable() {
    FrankfurterProvider p = provider();
    server.stop(0);

    assertThrows(ServicioNoDisponibleException.class, () -> p.obtenerTasa("EUR"));
  }

  @Test
  void invalidJsonIsServiceUnavailableWithoutRetry() {
    responder(200, "<html>not json</html>");

    assertThrows(ServicioNoDisponibleException.class, () -> provider().obtenerTasa("EUR"));
    assertEquals(1, calls.get());
  }

  @Test
  void answerWithoutRateIsServiceUnavailable() {
    responder(200, "{\"date\":\"2026-12-08\",\"base\":\"USD\",\"quote\":\"EUR\"}");

    assertThrows(ServicioNoDisponibleException.class, () -> provider().obtenerTasa("EUR"));
  }

  @Test
  void defaultBaseUrlIsFrankfurterV2WhenTheKeyIsMissing() {
    // The test config.properties has no rates.* keys, so the defaults apply
    assertEquals("https://api.frankfurter.dev/v2", ec.edu.monster.config.IntegrationConfig.getRatesBaseUrl());
  }
}
