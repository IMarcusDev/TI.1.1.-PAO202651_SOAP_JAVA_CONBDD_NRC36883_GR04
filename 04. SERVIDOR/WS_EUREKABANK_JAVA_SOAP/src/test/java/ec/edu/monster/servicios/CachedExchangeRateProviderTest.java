package ec.edu.monster.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
class CachedExchangeRateProviderTest {
  private static final Instant INICIO = Instant.parse("2026-12-12T15:00:00Z");

  /** Proveedor falso que cuenta las llamadas y puede fallar a pedido. */
  private static class ProveedorFalso implements ExchangeRateProvider {
    int llamadas = 0;
    boolean falla = false;

    @Override
    public TasaCambio obtenerTasa(String origen, String destino) throws Exception {
      llamadas++;
      if (falla)
        throw new Exception(TASA_NO_DISPONIBLE);
      return new TasaCambio(origen, destino, new BigDecimal("0.86"), LocalDate.of(2026, 12, 11), PROVEEDOR);
    }
  }

  /** Reloj que avanza a pedido. */
  private static class Reloj extends Clock {
    Instant ahora = INICIO;

    @Override
    public java.time.ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return ahora;
    }
  }

  @Test
  void dentroDeLos60MinutosUsaLaTasaGuardada() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    Reloj reloj = new Reloj();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), reloj);

    TasaCambio primera = cache.obtenerTasa("USD", "EUR");
    reloj.ahora = INICIO.plus(Duration.ofMinutes(59));
    TasaCambio segunda = cache.obtenerTasa("usd", "eur");

    assertSame(primera, segunda);
    assertEquals(1, falso.llamadas);
  }

  @Test
  void pasados60MinutosVuelveAConsultar() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    Reloj reloj = new Reloj();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), reloj);

    cache.obtenerTasa("USD", "EUR");
    reloj.ahora = INICIO.plus(Duration.ofMinutes(60));
    cache.obtenerTasa("USD", "EUR");

    assertEquals(2, falso.llamadas);
  }

  @Test
  void nuncaUsaUnaTasaVencidaSiElProveedorFalla() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    Reloj reloj = new Reloj();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), reloj);

    cache.obtenerTasa("USD", "EUR");
    reloj.ahora = INICIO.plus(Duration.ofMinutes(61));
    falso.falla = true;

    Exception e = assertThrows(Exception.class, () -> cache.obtenerTasa("USD", "EUR"));
    assertEquals(ExchangeRateProvider.TASA_NO_DISPONIBLE, e.getMessage());
  }

  @Test
  void cadaMonedaTieneSuPropiaEntrada() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), new Reloj());

    cache.obtenerTasa("USD", "EUR");
    cache.obtenerTasa("USD", "GBP");
    cache.obtenerTasa("USD", "EUR");

    assertEquals(2, falso.llamadas);
  }

  // revisado y aprobado por Marcos Escobar: la caché va por par de monedas.
  @Test
  void cadaParTieneSuPropiaEntrada() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), new Reloj());

    TasaCambio usdEur = cache.obtenerTasa("USD", "EUR");
    TasaCambio eurUsd = cache.obtenerTasa("EUR", "USD");
    cache.obtenerTasa("eur", "usd");

    assertEquals(2, falso.llamadas);
    assertEquals("USD", usdEur.origen());
    assertEquals("EUR", eurUsd.origen());
    assertEquals("USD", eurUsd.destino());
  }

  @Test
  void unErrorNoQuedaGuardado() throws Exception {
    ProveedorFalso falso = new ProveedorFalso();
    CachedExchangeRateProvider cache = new CachedExchangeRateProvider(falso, Duration.ofMinutes(60), new Reloj());

    falso.falla = true;
    assertThrows(Exception.class, () -> cache.obtenerTasa("USD", "EUR"));
    falso.falla = false;
    cache.obtenerTasa("USD", "EUR");

    assertEquals(2, falso.llamadas);
  }
}
