package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** The view reads Conversion and TasaCambio through EL: JavaBean getters are required. */
class ConversionTest {

  @Test
  void conversionExposesEveryFieldThroughGetters() {
    Conversion c = new Conversion("USD", "EUR", new BigDecimal("0.92288"), new BigDecimal("100.00"),
        new BigDecimal("92.29"), LocalDate.of(2026, 12, 8), true);

    assertEquals("USD", c.getMonedaOrigen());
    assertEquals("EUR", c.getMonedaDestino());
    assertEquals(new BigDecimal("0.92288"), c.getTasa());
    assertEquals(new BigDecimal("100.00"), c.getImporte());
    assertEquals(new BigDecimal("92.29"), c.getResultado());
    assertEquals(LocalDate.of(2026, 12, 8), c.getFecha());
    assertEquals("08/12/2026", c.getFechaFormateada());
    assertTrue(c.isDesactualizada());
  }

  @Test
  void tasaCambioExposesEveryFieldAndCanBeMarkedStale() {
    TasaCambio t = new TasaCambio("USD", "GBP", new BigDecimal("0.77011"), LocalDate.of(2026, 12, 8), false);
    TasaCambio vieja = t.comoDesactualizada();

    assertEquals("USD", t.getMonedaBase());
    assertEquals("GBP", t.getMonedaDestino());
    assertEquals(new BigDecimal("0.77011"), t.getTasa());
    assertEquals(LocalDate.of(2026, 12, 8), t.getFecha());
    assertFalse(t.isDesactualizada());
    assertTrue(vieja.isDesactualizada());
    assertEquals(t.getTasa(), vieja.getTasa());
  }
}
