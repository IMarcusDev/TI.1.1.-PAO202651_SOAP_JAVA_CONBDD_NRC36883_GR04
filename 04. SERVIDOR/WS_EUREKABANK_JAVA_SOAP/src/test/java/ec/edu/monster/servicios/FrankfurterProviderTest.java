package ec.edu.monster.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

// revisado y aprobado por Marcos Escobar
// Frankfurter falso en un puerto local: las pruebas no salen a internet.
class FrankfurterProviderTest {
  private HttpServer servidor;
  private final AtomicReference<String> ruta = new AtomicReference<>();
  private volatile int estado = 200;
  private volatile String cuerpo = "";
  private volatile long demoraMs = 0;

  @BeforeEach
  void iniciar() throws Exception {
    servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    servidor.createContext("/", intercambio -> {
      ruta.set(intercambio.getRequestURI().getPath());
      try {
        Thread.sleep(demoraMs);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
      byte[] datos = cuerpo.getBytes(StandardCharsets.UTF_8);
      intercambio.sendResponseHeaders(estado, datos.length == 0 ? -1 : datos.length);
      if (datos.length > 0)
        try (OutputStream salida = intercambio.getResponseBody()) {
          salida.write(datos);
        }
      intercambio.close();
    });
    servidor.start();
  }

  @AfterEach
  void detener() {
    servidor.stop(0);
  }

  private FrankfurterProvider proveedor(Duration tiempo) {
    return new FrankfurterProvider("http://127.0.0.1:" + servidor.getAddress().getPort() + "/v2/", tiempo);
  }

  private static void assertMensaje(String esperado, Executable accion) {
    Exception e = assertThrows(Exception.class, accion);
    assertEquals(esperado, e.getMessage());
  }

  @Test
  void leeTasaYFechaDeLaRespuesta() throws Exception {
    cuerpo = "{\"date\":\"2026-12-11\",\"base\":\"USD\",\"quote\":\"EUR\",\"rate\":0.8625}";

    TasaCambio tasa = proveedor(Duration.ofSeconds(5)).obtenerTasa("eur");

    assertEquals("/v2/rate/USD/EUR", ruta.get());
    assertEquals("EUR", tasa.moneda());
    assertEquals(0, tasa.tasa().compareTo(new java.math.BigDecimal("0.8625")));
    assertEquals(LocalDate.of(2026, 12, 11), tasa.fecha());
    assertEquals("Frankfurter", tasa.proveedor());
  }

  @Test
  void monedaQueElProveedorNoReconoceEsNoAdmitida() {
    estado = 422;
    cuerpo = "{\"status\":422,\"message\":\"invalid currency: XYZ\"}";
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> proveedor(Duration.ofSeconds(5)).obtenerTasa("XYZ"));
  }

  @Test
  void respuesta404EsMonedaNoAdmitida() {
    estado = 404;
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> proveedor(Duration.ofSeconds(5)).obtenerTasa("ABC"));
  }

  @Test
  void errorDelServidorEsTasaNoDisponible() {
    estado = 500;
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> proveedor(Duration.ofSeconds(5)).obtenerTasa("EUR"));
  }

  @Test
  void tiempoAgotadoEsTasaNoDisponible() {
    demoraMs = 1500;
    cuerpo = "{\"date\":\"2026-12-11\",\"rate\":0.86}";
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> proveedor(Duration.ofMillis(300)).obtenerTasa("EUR"));
  }

  @Test
  void codigoConFormatoInvalidoNoSeConsulta() {
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> proveedor(Duration.ofSeconds(5)).obtenerTasa("E/R"));
    assertEquals(null, ruta.get());
  }

  @Test
  void respuestaSinTasaNoSeUsa() {
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE,
      () -> FrankfurterProvider.leer("{\"date\":\"2026-12-11\"}", "EUR"));
  }

  @Test
  void tasaCeroONegativaNoSeUsa() {
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE,
      () -> FrankfurterProvider.leer("{\"date\":\"2026-12-11\",\"rate\":0}", "EUR"));
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE,
      () -> FrankfurterProvider.leer("{\"date\":\"2026-12-11\",\"rate\":-1.5}", "EUR"));
  }

  @Test
  void fechaInvalidaNoSeUsa() {
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE,
      () -> FrankfurterProvider.leer("{\"date\":\"2026-13-45\",\"rate\":0.9}", "EUR"));
  }

  @Test
  void tasaEnNotacionCientificaSeLee() throws Exception {
    TasaCambio tasa = FrankfurterProvider.leer("{\"rate\":1.5E2,\"date\":\"2026-12-11\"}", "JPY");
    assertEquals(0, tasa.tasa().compareTo(new java.math.BigDecimal("150")));
  }
}
