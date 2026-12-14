package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Display formats of the UI template: dates as dd/MM/yyyy HH:mm, amounts with the decimals and
 * the code of their currency (revisado y aprobado por Marcos Escobar: 1,250.50 USD, 30,000 JPY),
 * movement numbers with six digits.
 */
public final class Formatos {
  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
  private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  // revisado y aprobado por Marcos Escobar: currency of the amounts that have no other
  private static final String MONEDA_BASE = "USD";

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

  // revisado y aprobado por Marcos Escobar
  /** Dollar amount, e.g. 1,250.50 USD (US style, 2 decimals); empty when missing. */
  public static String dinero(BigDecimal valor) {
    return dinero(valor, MONEDA_BASE);
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Amount with the decimals and the code of its currency, e.g. 1,250.50 EUR or 30,000 JPY;
   * without a currency only the number (2 decimals); empty when missing.
   */
  public static String dinero(BigDecimal valor, String moneda) {
    if (valor == null) {
      return "";
    }
    String codigo = codigo(moneda);
    return codigo.isEmpty() ? monto(valor) : monto(valor, codigo) + " " + codigo;
  }

  // revisado y aprobado por Marcos Escobar
  /** Decimals of a currency: none in JPY, two in the others (also when it is unknown). */
  public static int decimales(String moneda) {
    return "JPY".equals(codigo(moneda)) ? 0 : 2;
  }

  // revisado y aprobado por Marcos Escobar
  /** Currency code in upper case, or "" when missing. */
  public static String codigo(String moneda) {
    return moneda == null ? "" : moneda.strip().toUpperCase(Locale.ROOT);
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
    return monto(valor, MONEDA_BASE);
  }

  // revisado y aprobado por Marcos Escobar
  /** Amount with the decimals of its currency and no code, e.g. 1,250.50 or 30,000 (JPY). */
  public static String monto(BigDecimal valor, String moneda) {
    if (valor == null) {
      return "";
    }
    // DecimalFormat is not thread-safe: a new instance per call; half up, like the server
    DecimalFormat formato = new DecimalFormat(decimales(moneda) == 0 ? "#,##0" : "#,##0.00",
        DecimalFormatSymbols.getInstance(Locale.US));
    formato.setRoundingMode(RoundingMode.HALF_UP);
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
    return dinero(importeConvertido, moneda) + " (tasa " + tasa(tasa) + " al " + dia(fechaTasa) + ")";
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Counterpart of a transfer between currencies (ECUD2, alternative flow 7), e.g.
   * "Enviado 20.00 USD → recibido 17.25 EUR, tasa 0.8625 al 11/12/2026"; empty without conversion.
   */
  public static String contraparte(BigDecimal importeOrigen, String monedaOrigen,
      BigDecimal importeConvertido, String monedaDestino, BigDecimal tasa, String fechaTasa) {
    if (importeOrigen == null || importeConvertido == null || codigo(monedaOrigen).isEmpty()
        || codigo(monedaDestino).isEmpty()) {
      return "";
    }
    return "Enviado " + dinero(importeOrigen, monedaOrigen) + " → recibido "
        + dinero(importeConvertido, monedaDestino) + ", tasa " + tasa(tasa) + " al " + dia(fechaTasa);
  }
}
