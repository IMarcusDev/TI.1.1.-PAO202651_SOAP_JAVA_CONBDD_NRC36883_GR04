package ec.edu.monster.modelos.servicios;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Payment QR codes on the client side: checks the content format and draws the PNG image
 * with ZXing. The content is EUREKABANK|PAY|&lt;uuid&gt; (same rule as the server): it never
 * carries an account, a balance or personal data, and it does not authorize a payment by itself.
 */
public final class CodigoQrService {
  public static final String FORMATO_INVALIDO = "El código QR no tiene un formato válido";
  /** Width and height of the PNG, in pixels. */
  public static final int LADO = 280;

  private static final Pattern CONTENIDO = Pattern.compile(
      "EUREKABANK\\|PAY\\|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

  private CodigoQrService() {
    // Utility class: only static methods, no instances
  }

  /** True when the (trimmed) content has the EUREKABANK|PAY|&lt;uuid&gt; format. */
  public static boolean esContenidoValido(String contenido) {
    return contenido != null && CONTENIDO.matcher(contenido.strip()).matches();
  }

  /** PNG image of the (trimmed) content; IllegalArgumentException when the format is wrong. */
  public static byte[] png(String contenido) {
    if (!esContenidoValido(contenido)) {
      throw new IllegalArgumentException(FORMATO_INVALIDO);
    }
    try {
      // Medium error correction and the standard 4-module quiet zone, easy to scan from a screen
      BitMatrix matriz = new QRCodeWriter().encode(contenido.strip(), BarcodeFormat.QR_CODE, LADO, LADO,
          Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 4));
      ByteArrayOutputStream salida = new ByteArrayOutputStream();
      MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
      return salida.toByteArray();
    } catch (WriterException e) {
      throw new IllegalStateException("No se pudo generar el código QR", e);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
