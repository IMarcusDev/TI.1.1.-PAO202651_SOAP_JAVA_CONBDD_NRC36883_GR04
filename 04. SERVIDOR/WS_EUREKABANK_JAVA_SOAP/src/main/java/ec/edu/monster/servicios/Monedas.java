package ec.edu.monster.servicios;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Monedas del sistema (mantenimiento multimoneda, RQF-003.1 y RQF-010). Las cuentas están en
 * USD, EUR, JPY o RUB; la calculadora admite además GBP, CAD, MXN, BRL, CHF y CNY. Todo
 * importe o equivalente se redondea a los decimales de su moneda: ninguno en JPY y dos en
 * las demás.
 */
public final class Monedas {
  public static final String USD = "USD";
  public static final String JPY = "JPY";

  /** Monedas en las que puede estar una cuenta (CK_MONEDA_CUENTA). */
  public static final List<String> DE_CUENTA = List.of("USD", "EUR", "JPY", "RUB");

  /** Monedas admitidas (ISO 4217) con su nombre en español, en el orden en que se muestran. */
  public static final Map<String, String> ADMITIDAS;

  static {
    Map<String, String> monedas = new LinkedHashMap<>();
    monedas.put("USD", "Dólar estadounidense");
    monedas.put("EUR", "Euro");
    monedas.put("GBP", "Libra esterlina");
    monedas.put("JPY", "Yen japonés");
    monedas.put("CAD", "Dólar canadiense");
    monedas.put("MXN", "Peso mexicano");
    monedas.put("BRL", "Real brasileño");
    monedas.put("CHF", "Franco suizo");
    monedas.put("CNY", "Yuan chino");
    monedas.put("RUB", "Rublo ruso");
    ADMITIDAS = Collections.unmodifiableMap(monedas);
  }

  private Monedas() {
  }

  /** Código en mayúsculas y sin espacios; vacío si no hay. */
  public static String normalizar(String codigo) {
    return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
  }

  /** Decimales con que se expresa un importe en la moneda: 0 en JPY y 2 en las demás. */
  public static int decimales(String codigo) {
    return JPY.equals(normalizar(codigo)) ? 0 : 2;
  }

  /** Redondeo mitad hacia arriba a los decimales de la moneda. */
  public static BigDecimal redondear(BigDecimal valor, String codigo) {
    return valor == null ? null : valor.setScale(decimales(codigo), RoundingMode.HALF_UP);
  }

  /** true si el importe tiene más decimales de los que admite la moneda (p. ej. 10,50 JPY). */
  public static boolean excedeDecimales(BigDecimal importe, String codigo) {
    return importe != null && importe.stripTrailingZeros().scale() > decimales(codigo);
  }

  /** Moneda de una cuenta; las filas sin moneda (versión anterior) se tratan como USD. */
  public static String deCuenta(String codigo) {
    String normal = normalizar(codigo);
    return normal.isEmpty() ? USD : normal;
  }
}
