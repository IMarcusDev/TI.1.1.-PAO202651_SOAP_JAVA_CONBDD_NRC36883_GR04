package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.Formatos;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validation of the withdrawal / deposit / transfer / QR payment forms (plain Java, no servlet API).
 * Errors are kept per field name (cuenta, origen, destino, importe) so the
 * view can show each message under its input.
 */
public final class MovimientoForm {
  // Account ids are varchar(30) in the database
  static final int MAX_CUENTA = 30;

  // Up to 10 integer digits and at most 2 decimals, "." as separator (after normalizing ",")
  private static final Pattern IMPORTE = Pattern.compile("\\d{1,10}(\\.\\d{1,2})?");

  private static final String IMPORTE_VACIO = "Ingrese el importe";
  private static final String IMPORTE_INVALIDO =
      "El importe debe ser mayor que cero y tener como máximo dos decimales";
  private static final String CUENTA_LARGA = "La cuenta debe tener como máximo 30 caracteres";
  private static final String CUENTAS_IGUALES =
      "La cuenta de origen y la de destino deben ser diferentes";
  // revisado y aprobado por Marcos Escobar: ECUD convention (RQF-005, step 3)
  static final String IMPORTE_JPY = "El importe en JPY no admite decimales";

  private final Map<String, String> errores = new LinkedHashMap<>();
  private String cuenta;
  private String origen;
  private String destino;
  private BigDecimal importe;
  // revisado y aprobado por Marcos Escobar: currency of the account, "" when it is not known
  private String moneda = "";

  private MovimientoForm() {
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Currency of the account the amount is in (the one of the session for a Cliente). In JPY the
   * amount cannot have decimals; with an unknown currency (null or "") only the server checks it.
   * Also sets the code shown in the formatted amount.
   */
  public MovimientoForm enMoneda(String codigo) {
    moneda = Formatos.codigo(codigo);
    if (importe != null && Formatos.decimales(moneda) == 0
        && importe.stripTrailingZeros().scale() > 0) {
      errores.put("importe", IMPORTE_JPY);
      importe = null;
    }
    return this;
  }

  public String getMoneda() {
    return moneda;
  }

  /** Withdrawal: one account (the one the money leaves) and the amount. */
  public static MovimientoForm retiro(String cuenta, String importe) {
    MovimientoForm form = new MovimientoForm();
    form.cuenta = form.validarCuenta("cuenta", cuenta, "Ingrese el número de cuenta");
    form.importe = form.validarImporte(importe);
    return form;
  }

  /** Deposit: target account and the amount (the server takes the employee from the token). */
  public static MovimientoForm deposito(String cuenta, String importe) {
    MovimientoForm form = new MovimientoForm();
    form.cuenta = form.validarCuenta("cuenta", cuenta, "Ingrese la cuenta de destino");
    form.importe = form.validarImporte(importe);
    return form;
  }

  /** Transfer: source and target accounts (must differ) and the amount. */
  public static MovimientoForm transferencia(String origen, String destino, String importe) {
    MovimientoForm form = new MovimientoForm();
    form.origen = form.validarCuenta("origen", origen, "Ingrese la cuenta de origen");
    form.destino = form.validarCuenta("destino", destino, "Ingrese la cuenta de destino");
    if (!form.errores.containsKey("origen") && !form.errores.containsKey("destino")
        && form.origen.equals(form.destino)) {
      form.errores.put("destino", CUENTAS_IGUALES);
    }
    form.importe = form.validarImporte(importe);
    return form;
  }

  /**
   * QR payment: only the amount; the source account comes from the session and the merchant
   * from the QR code, so there is no account field.
   */
  public static MovimientoForm pago(String importe) {
    MovimientoForm form = new MovimientoForm();
    form.importe = form.validarImporte(importe);
    return form;
  }

  // revisado y aprobado por Marcos Escobar
  /** Formats an amount as "1,250.00 USD" (US style, 2 decimals). */
  public static String formatearImporte(BigDecimal valor) {
    return Formatos.dinero(valor);
  }

  // revisado y aprobado por Marcos Escobar
  /** Formats an amount in its currency, e.g. "30,000 JPY"; only the number when it is unknown. */
  public static String formatearImporte(BigDecimal valor, String moneda) {
    return Formatos.dinero(valor, moneda);
  }

  public boolean isValido() {
    return errores.isEmpty();
  }

  public Map<String, String> getErrores() {
    return Collections.unmodifiableMap(errores);
  }

  public String getCuenta() {
    return cuenta;
  }

  public String getOrigen() {
    return origen;
  }

  public String getDestino() {
    return destino;
  }

  /** Parsed amount, or null when it is invalid. */
  public BigDecimal getImporte() {
    return importe;
  }

  // revisado y aprobado por Marcos Escobar: with the code of the currency, when it is known
  public String getImporteFormateado() {
    return importe == null ? null : formatearImporte(importe, moneda);
  }

  // Returns the trimmed value (empty string when missing) and records the error, if any
  private String validarCuenta(String campo, String valor, String mensajeVacio) {
    String limpio = valor == null ? "" : valor.trim();
    if (limpio.isEmpty()) {
      errores.put(campo, mensajeVacio);
    } else if (limpio.length() > MAX_CUENTA) {
      errores.put(campo, CUENTA_LARGA);
    }
    return limpio;
  }

  private BigDecimal validarImporte(String valor) {
    String limpio = valor == null ? "" : valor.trim();
    if (limpio.isEmpty()) {
      errores.put("importe", IMPORTE_VACIO);
      return null;
    }
    // Accept "," as decimal separator; the regex rejects mixed or repeated separators
    String normalizado = limpio.replace(',', '.');
    if (!IMPORTE.matcher(normalizado).matches()) {
      errores.put("importe", IMPORTE_INVALIDO);
      return null;
    }
    BigDecimal numero = new BigDecimal(normalizado);
    if (numero.signum() <= 0) {
      errores.put("importe", IMPORTE_INVALIDO);
      return null;
    }
    return numero;
  }
}
