package ec.edu.monster.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.dto.TasaCambio;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import org.junit.jupiter.api.Test;

/** Cache with TTL and stale fallback, driven by a fake provider and a test clock. */
class CachedExchangeRateProviderTest {
  private static final Duration TTL = Duration.ofMinutes(30);

  private final MutableClock clock = new MutableClock();
  private final FakeProvider fake = new FakeProvider();
  private final CachedExchangeRateProvider cache = new CachedExchangeRateProvider(fake, TTL, clock);

  /** Answers (or failures) queued by each test; counts the calls. */
  private static class FakeProvider implements ExchangeRateProvider {
    final Deque<Object> answers = new ArrayDeque<>();
    int calls;

    @Override
    public TasaCambio obtenerTasa(String monedaDestino) {
      calls++;
      Object next = answers.size() > 1 ? answers.poll() : answers.peek();
      if (next instanceof RuntimeException e) {
        throw e;
      }
      return (TasaCambio) next;
    }
  }

  private static TasaCambio tasa(String moneda, String valor, int dia) {
    return new TasaCambio("USD", moneda, new BigDecimal(valor), LocalDate.of(2026, 12, dia), false);
  }

  @Test
  void secondRequestWithinTtlIsServedFromCache() {
    fake.answers.add(tasa("EUR", "0.92288", 8));

    cache.obtenerTasa("EUR");
    clock.advance(TTL.minusSeconds(1));
    TasaCambio segunda = cache.obtenerTasa("eur");

    assertEquals(1, fake.calls);
    assertEquals(new BigDecimal("0.92288"), segunda.getTasa());
    assertFalse(segunda.isDesactualizada());
  }

  @Test
  void eachCurrencyHasItsOwnEntry() {
    fake.answers.add(tasa("EUR", "0.92288", 8));
    fake.answers.add(tasa("GBP", "0.77011", 8));

    assertEquals("EUR", cache.obtenerTasa("EUR").getMonedaDestino());
    assertEquals("GBP", cache.obtenerTasa("GBP").getMonedaDestino());
    assertEquals(2, fake.calls);
  }

  @Test
  void rateIsRefreshedAfterTtl() {
    fake.answers.add(tasa("EUR", "0.92288", 8));
    fake.answers.add(tasa("EUR", "0.93000", 9));

    cache.obtenerTasa("EUR");
    clock.advance(TTL);
    TasaCambio nueva = cache.obtenerTasa("EUR");

    assertEquals(2, fake.calls);
    assertEquals(new BigDecimal("0.93000"), nueva.getTasa());
    assertEquals(LocalDate.of(2026, 12, 9), nueva.getFecha());
  }

  @Test
  void expiredRateIsReturnedAsStaleWhenTheServiceFails() {
    fake.answers.add(tasa("EUR", "0.92288", 8));
    fake.answers.add(new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE));

    cache.obtenerTasa("EUR");
    clock.advance(TTL.plusMinutes(1));
    TasaCambio vieja = cache.obtenerTasa("EUR");

    assertTrue(vieja.isDesactualizada());
    assertEquals(new BigDecimal("0.92288"), vieja.getTasa());
    assertEquals(LocalDate.of(2026, 12, 8), vieja.getFecha());
    assertEquals(2, fake.calls);
  }

  @Test
  void withoutPreviousRateTheFailureHasAClearMessage() {
    fake.answers.add(new ServicioNoDisponibleException("timeout"));

    ServicioNoDisponibleException e =
        assertThrows(ServicioNoDisponibleException.class, () -> cache.obtenerTasa("EUR"));

    assertEquals("El servicio de tasas de cambio no está disponible, intente más tarde", e.getMessage());
  }

  @Test
  void unsupportedCurrencyIsNotHiddenByTheCache() {
    fake.answers.add(new MonedaNoSoportadaException("XXX"));

    MonedaNoSoportadaException e =
        assertThrows(MonedaNoSoportadaException.class, () -> cache.obtenerTasa("XXX"));

    assertEquals("Moneda no soportada: XXX", e.getMessage());
  }

  @Test
  void aFailureDoesNotEraseTheCachedRate() {
    fake.answers.add(tasa("EUR", "0.92288", 8));
    fake.answers.add(new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE));

    cache.obtenerTasa("EUR");
    clock.advance(TTL);
    cache.obtenerTasa("EUR");
    clock.advance(TTL);
    TasaCambio otraVez = cache.obtenerTasa("EUR");

    assertTrue(otraVez.isDesactualizada());
    assertEquals(new BigDecimal("0.92288"), otraVez.getTasa());
  }
}
