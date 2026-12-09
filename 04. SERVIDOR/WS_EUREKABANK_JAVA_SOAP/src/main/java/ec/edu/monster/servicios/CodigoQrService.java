package ec.edu.monster.servicios;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Contenido de los códigos QR de pago y referencias de los comprobantes.
 * El QR solo lleva un token (UUID): nunca la cuenta, el saldo ni datos personales,
 * y el token por sí solo no autoriza un pago.
 */
public class CodigoQrService {
  public static final String PREFIJO = "EUREKABANK|PAY|";
  public static final String FORMATO_INVALIDO = "El código QR no tiene un formato válido";

  private static final Pattern UUID_TEXTO =
    Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
  private static final DateTimeFormatter FECHA_REFERENCIA = DateTimeFormatter.ofPattern("yyyyMMdd");

  /** Texto que se codifica en la imagen QR: EUREKABANK|PAY|&lt;uuid&gt;. */
  public static String contenido(String token) {
    return PREFIJO + token;
  }

  /** Token (en minúsculas) de un contenido leído por la cámara o escrito a mano. */
  public static String extraerToken(String contenido) throws Exception {
    String texto = contenido == null ? "" : contenido.trim();

    if (!texto.startsWith(PREFIJO))
      throw new Exception(FORMATO_INVALIDO);

    String token = texto.substring(PREFIJO.length());
    if (!UUID_TEXTO.matcher(token).matches())
      throw new Exception(FORMATO_INVALIDO);

    return token.toLowerCase(Locale.ROOT);
  }

  public static String nuevoToken() {
    return UUID.randomUUID().toString();
  }

  /** Referencia del comprobante: PQR-AAAAMMDD-número de movimiento con 8 dígitos. */
  public static String referencia(LocalDate fecha, int idMovimiento) {
    return "PQR-" + fecha.format(FECHA_REFERENCIA) + "-" + String.format("%08d", idMovimiento);
  }
}
