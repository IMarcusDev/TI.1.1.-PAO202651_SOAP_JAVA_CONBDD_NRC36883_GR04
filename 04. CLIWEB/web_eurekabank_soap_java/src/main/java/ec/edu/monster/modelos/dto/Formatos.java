package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Display formats of the UI template: dates as dd/MM/yyyy HH:mm, amounts with two
 * decimals and a dollar sign, movement numbers with six digits.
 */
public final class Formatos {
  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
  private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private Formatos() {
    // Utility class: only static methods, no instances
  }

  /** Server date (ISO, e.g. 2026-11-03T09:15:00) as 03/11/2026 09:15; anything else unchanged. */
  public static String fecha(String iso) {
    if (iso == null || iso.isBlank()) {
      return "";
    }
    try {
      return LocalDateTime.parse(iso).format(FECHA);
    } catch (DateTimeParseException e) {
      return iso;
    }
  }

  /** Dollar amount, e.g. $ 1,250.50 (US style, always 2 decimals); empty when missing. */
  public static String dinero(BigDecimal valor) {
    if (valor == null) {
      return "";
    }
    // DecimalFormat is not thread-safe: a new instance per call
    DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    return "$ " + formato.format(valor);
  }

  /** Reference account of a movement, or "-" when it has none. */
  public static String referencia(String cuenta) {
    return cuenta == null || cuenta.isBlank() ? "-" : cuenta;
  }

  /** Movement number with six digits, e.g. 000006. */
  public static String numeroMovimiento(int numero) {
    return String.format("%06d", numero);
  }

  // revisado y aprobado por Marcos Escobar
  /** Amount with two decimals and no currency sign, e.g. 1,250.50; empty when missing. */
  public static String monto(BigDecimal valor) {
    if (valor == null) {
      return "";
    }
    DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    return formato.format(valor);
  }

  // revisado y aprobado por Marcos Escobar
  /** Exchange rate as sent by the server, without trailing zeros, e.g. 0.92404; empty when missing. */
  public static String tasa(BigDecimal valor) {
    return valor == null ? "" : valor.stripTrailingZeros().toPlainString();
  }

  // revisado y aprobado por Marcos Escobar
  /** Rate date (ISO, e.g. 2026-12-11) as 11/12/2026; anything else unchanged. */
  public static String dia(String iso) {
    if (iso == null || iso.isBlank()) {
      return "";
    }
    try {
      return LocalDate.parse(iso).format(DIA);
    } catch (DateTimeParseException e) {
      return iso;
    }
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Equivalent of a transfer with conversion, e.g. "18.48 EUR (tasa 0.92404 al 12/12/2026)";
   * empty when the movement has no conversion.
   */
  public static String equivalente(BigDecimal importeConvertido, String moneda, BigDecimal tasa,
      String fechaTasa) {
    if (importeConvertido == null || moneda == null || moneda.isBlank()) {
      return "";
    }
    return monto(importeConvertido) + " " + moneda + " (tasa " + tasa(tasa) + " al " + dia(fechaTasa) + ")";
  }
}
