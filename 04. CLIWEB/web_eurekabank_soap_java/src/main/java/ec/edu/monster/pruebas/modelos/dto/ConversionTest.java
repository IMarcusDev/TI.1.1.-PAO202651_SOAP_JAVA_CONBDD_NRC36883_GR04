package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** View formats of the server conversion (ECUD10 step 9) and of the movement equivalent. */
class ConversionTest {
  private final Conversion conversion = new Conversion(new BigDecimal("20.00"), "USD", "EUR",
      new BigDecimal("0.92404000"), new BigDecimal("18.48"), "2026-12-12", new BigDecimal("1480.00"),
      "Frankfurter");

  @Test
  void summaryFollowsTheEcudWording() {
    assertEquals("20.00 USD = 18.48 EUR (tasa 0.92404 al 12/12/2026). Valor referencial.",
        conversion.getResumen());
  }

  @Test
  void gettersFormatForTheView() {
    assertEquals("0.92404", conversion.getTasaFormateada());
    assertEquals("18.48", conversion.getImporteConvertidoFormateado());
    assertEquals("12/12/2026", conversion.getFechaTasaFormateada());
    assertEquals("1,480.00 USD", conversion.getSaldoRestanteFormateado());
    assertEquals("20.00", conversion.getImportePlano());
    assertEquals("Frankfurter", conversion.getProveedor());
  }

  @Test
  void equivalenteIsEmptyWithoutConversion() {
    assertEquals("", Formatos.equivalente(null, null, null, null));
    // revisado y aprobado por Marcos Escobar: JPY has no decimals
    assertEquals("1,694 JPY (tasa 156.36 al 11/12/2026)", Formatos.equivalente(
        new BigDecimal("1694.18"), "JPY", new BigDecimal("156.36"), "2026-12-11"));
  }

  @Test
  void unknownDateFormatIsKept() {
    assertEquals("12-12-2026", Formatos.dia("12-12-2026"));
    assertEquals("", Formatos.dia(null));
  }
}
