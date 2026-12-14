package ec.edu.monster.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
class MonedasTest {
  @Test
  void elYenNoTieneDecimalesYLasDemasDos() {
    assertEquals(0, Monedas.decimales("JPY"));
    assertEquals(0, Monedas.decimales(" jpy "));
    for (String moneda : new String[] { "USD", "EUR", "RUB", "GBP" })
      assertEquals(2, Monedas.decimales(moneda));
  }

  @Test
  void redondeaMitadHaciaArribaSegunLaMoneda() {
    assertEquals(new BigDecimal("1841"), Monedas.redondear(new BigDecimal("1840.6585"), "JPY"));
    assertEquals(new BigDecimal("1840"), Monedas.redondear(new BigDecimal("1840.4999"), "JPY"));
    assertEquals(new BigDecimal("17.26"), Monedas.redondear(new BigDecimal("17.255"), "EUR"));
  }

  @Test
  void soloElYenRechazaDecimales() {
    assertTrue(Monedas.excedeDecimales(new BigDecimal("10.5"), "JPY"));
    assertFalse(Monedas.excedeDecimales(new BigDecimal("10.00"), "JPY"));
    assertFalse(Monedas.excedeDecimales(new BigDecimal("10.55"), "EUR"));
  }

  @Test
  void lasCuentasSonDeCuatroMonedasYSinMonedaEsUsd() {
    assertEquals(java.util.List.of("USD", "EUR", "JPY", "RUB"), Monedas.DE_CUENTA);
    assertEquals("USD", Monedas.deCuenta(null));
    assertEquals("EUR", Monedas.deCuenta("eur"));
  }
}
