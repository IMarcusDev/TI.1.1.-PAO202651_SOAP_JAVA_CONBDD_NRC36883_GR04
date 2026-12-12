package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.integration.ExchangeRateProvider;
import ec.edu.monster.integration.MonedaNoSoportadaException;
import ec.edu.monster.integration.ServicioNoDisponibleException;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.TasaCambio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** USD amount -> target currency, informative only (no balance is touched). */
class ConversionServiceTest {
  private final List<String> pedidas = new ArrayList<>();
  private BigDecimal tasa = new BigDecimal("0.92288");
  private boolean desactualizada;

  private final ExchangeRateProvider fake = moneda -> {
    pedidas.add(moneda);
    return new TasaCambio("USD", moneda, tasa, LocalDate.of(2026, 12, 8), desactualizada);
  };
  private final ConversionService service = new ConversionService(fake);

  @Test
  void offersTheConfirmedTargetCurrencies() {
    assertEquals(List.of("EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY"), service.getMonedas());
  }

  @Test
  void labelsEachCurrencyWithItsNameInParentheses() {
    assertEquals(List.of("EUR (Euro)", "GBP (Libra esterlina)", "JPY (Yen japonés)", "CAD (Dólar canadiense)",
        "MXN (Peso mexicano)", "BRL (Real brasileño)", "CHF (Franco suizo)", "CNY (Yuan chino)"),
        service.getMonedas().stream().map(ConversionService::etiqueta).toList());
  }

  @Test
  void convertsUsingTheProviderRate() {
    Conversion c = service.convertir(new BigDecimal("100"), "EUR");

    assertEquals("USD", c.getMonedaOrigen());
    assertEquals("EUR", c.getMonedaDestino());
    assertEquals(new BigDecimal("0.92288"), c.getTasa());
    assertEquals(new BigDecimal("100"), c.getImporte());
    assertEquals(new BigDecimal("92.29"), c.getResultado());
    assertEquals(LocalDate.of(2026, 12, 8), c.getFecha());
    assertFalse(c.isDesactualizada());
    assertEquals(List.of("EUR"), pedidas);
  }

  @ParameterizedTest
  @CsvSource({
      // importe, tasa, resultado (HALF_EVEN to 2 decimals)
      "1.00, 0.125, 0.12",
      "1.00, 0.135, 0.14",
      "10.00, 0.0005, 0.00",
      "2.50, 160.77, 401.92",
      "0, 0.92288, 0.00"
  })
  void resultIsRoundedHalfEvenToTwoDecimals(String importe, String valorTasa, String esperado) {
    tasa = new BigDecimal(valorTasa);

    Conversion c = service.convertir(new BigDecimal(importe), "JPY");

    assertEquals(new BigDecimal(esperado), c.getResultado());
  }

  @Test
  void targetCodeIsNormalized() {
    Conversion c = service.convertir(BigDecimal.ONE, " gbp ");

    assertEquals("GBP", c.getMonedaDestino());
    assertEquals(List.of("GBP"), pedidas);
  }

  @Test
  void staleRateIsFlaggedInTheConversion() {
    desactualizada = true;

    assertTrue(service.convertir(BigDecimal.TEN, "EUR").isDesactualizada());
  }

  @Test
  void nullAmountIsRejectedWithoutCallingTheApi() {
    IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> service.convertir(null, "EUR"));

    assertEquals("Ingrese el importe a convertir", e.getMessage());
    assertTrue(pedidas.isEmpty());
  }

  @Test
  void negativeAmountIsRejectedWithoutCallingTheApi() {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> service.convertir(new BigDecimal("-0.01"), "EUR"));

    assertEquals("El importe no puede ser negativo", e.getMessage());
    assertTrue(pedidas.isEmpty());
  }

  @Test
  void currencyOutsideTheListIsRejectedWithoutCallingTheApi() {
    MonedaNoSoportadaException e =
        assertThrows(MonedaNoSoportadaException.class, () -> service.convertir(BigDecimal.TEN, "XXX"));

    assertEquals("Moneda no soportada: XXX", e.getMessage());
    assertTrue(pedidas.isEmpty());
  }

  @Test
  void missingCurrencyIsRejected() {
    IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> service.convertir(BigDecimal.TEN, " "));

    assertEquals("Seleccione la moneda de destino", e.getMessage());
    assertTrue(pedidas.isEmpty());
  }

  @Test
  void providerFailureReachesTheCaller() {
    ConversionService caido = new ConversionService(moneda -> {
      throw new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE);
    });

    ServicioNoDisponibleException e =
        assertThrows(ServicioNoDisponibleException.class, () -> caido.convertir(BigDecimal.TEN, "EUR"));

    assertEquals("El servicio de tasas de cambio no está disponible, intente más tarde", e.getMessage());
  }
}
