package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Display formats of the movement history (UI template). */
class FormatosTest {

  @ParameterizedTest
  @CsvSource({
      "2026-11-03T09:15:00, 03/11/2026 09:15",
      "2026-01-05T23:59:59, 05/01/2026 23:59",
      "no es fecha, no es fecha"
  })
  void serverDatesAreShownAsDayMonthYearHourMinute(String iso, String esperado) {
    assertEquals(esperado, Formatos.fecha(iso));
  }

  @Test
  void missingDateIsEmpty() {
    assertEquals("", Formatos.fecha(null));
    assertEquals("", Formatos.fecha(" "));
  }

  @Test
  void amountsHaveDollarSignThousandsSeparatorAndTwoDecimals() {
    assertEquals("1,250.00 USD", Formatos.dinero(new BigDecimal("1250")));
    assertEquals("0.50 USD", Formatos.dinero(new BigDecimal("0.5")));
    assertEquals("", Formatos.dinero(null));
  }

  @Test
  void movementNumberHasSixDigits() {
    assertEquals("000006", Formatos.numeroMovimiento(6));
    assertEquals("123456", Formatos.numeroMovimiento(123456));
  }

  @Test
  void emptyReferenceIsShownAsDash() {
    assertEquals("-", Formatos.referencia(null));
    assertEquals("-", Formatos.referencia(""));
    assertEquals("00100002", Formatos.referencia("00100002"));
  }

  // ---------- revisado y aprobado por Marcos Escobar: amounts per currency ----------

  @Test
  void dineroUsesTheCodeAndTheDecimalsOfTheCurrency() {
    assertEquals("1,250.50 EUR", Formatos.dinero(new BigDecimal("1250.5"), "eur"));
    assertEquals("30,000 JPY", Formatos.dinero(new BigDecimal("30000.00"), "JPY"));
    assertEquals("1,841 JPY", Formatos.dinero(new BigDecimal("1840.50"), "JPY"));
    assertEquals("15,000.00 RUB", Formatos.dinero(new BigDecimal("15000"), "RUB"));
    assertEquals("12.30", Formatos.dinero(new BigDecimal("12.3"), null));
    assertEquals("", Formatos.dinero(null, "USD"));
  }

  @Test
  void decimalesIsZeroOnlyForJpy() {
    assertEquals(0, Formatos.decimales("jpy"));
    assertEquals(2, Formatos.decimales("USD"));
    assertEquals(2, Formatos.decimales(null));
  }

  @Test
  void contraparteDescribesBothSidesOfAConversion() {
    assertEquals("Enviado 10.55 EUR → recibido 1,840 JPY, tasa 174.45 al 14/12/2026",
        Formatos.contraparte(new BigDecimal("10.55"), "EUR", new BigDecimal("1840"), "JPY",
            new BigDecimal("174.45"), "2026-12-14"));
    assertEquals("", Formatos.contraparte(null, null, null, null, null, null));
  }
}
