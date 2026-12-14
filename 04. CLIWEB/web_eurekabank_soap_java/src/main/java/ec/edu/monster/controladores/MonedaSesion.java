package ec.edu.monster.controladores;

import jakarta.servlet.http.HttpSession;

// revisado y aprobado por Marcos Escobar
/**
 * Currency of the account of a Cliente, stored in the session at login (D8 of the multicurrency
 * maintenance). An employee has none: the account changes in every operation.
 */
public final class MonedaSesion {
  /** Session attribute with the currency code (USD, EUR, JPY or RUB). */
  public static final String ATRIBUTO = "moneda";
  /** ECUD13, alternative flow 5: the QR payment only works for USD accounts. */
  public static final String QR_SOLO_USD = "El pago con QR solo está disponible para cuentas en USD";

  private MonedaSesion() {
  }

  /** Currency of the Cliente of the session, or null for an employee or when it is not known. */
  public static String de(HttpSession session) {
    if (session == null) {
      return null;
    }
    Object moneda = session.getAttribute(ATRIBUTO);
    return moneda instanceof String value && !value.isBlank() ? value : null;
  }

  /** True when the account of the session is known and is not in USD. */
  public static boolean bloqueaPagoQr(HttpSession session) {
    String moneda = de(session);
    return moneda != null && !"USD".equals(moneda);
  }
}
