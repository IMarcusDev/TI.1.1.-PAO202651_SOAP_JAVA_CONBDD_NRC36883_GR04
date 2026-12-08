package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Format of the payment QR content and the PNG image drawn with ZXing. */
class CodigoQrServiceTest {
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

  @ParameterizedTest
  @ValueSource(strings = {QR, "EUREKABANK|PAY|A3F15D8E-9A21-4E72-8D51-3C7F6B2A91D0",
      "  EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0  "})
  void validContentIsAccepted(String contenido) {
    assertTrue(CodigoQrService.esContenidoValido(contenido));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "   ", "EUREKABANK|PAY|", "EUREKABANK|PAY|no-es-uuid",
      "eurekabank|pay|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
      "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0|00100001",
      "OTRO|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0", "https://evil.example/?q=1"})
  void anyOtherContentIsRejected(String contenido) {
    assertFalse(CodigoQrService.esContenidoValido(contenido));
  }

  @Test
  void formatErrorMessageMatchesTheServer() {
    assertEquals("El código QR no tiene un formato válido", CodigoQrService.FORMATO_INVALIDO);
  }

  @Test
  void pngEncodesTheContentAndCanBeReadBack() throws Exception {
    byte[] png = CodigoQrService.png(QR);

    // PNG signature
    assertEquals((byte) 0x89, png[0]);
    assertEquals('P', png[1]);
    BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(png));
    assertNotNull(imagen);
    assertEquals(CodigoQrService.LADO, imagen.getWidth());
    assertEquals(CodigoQrService.LADO, imagen.getHeight());
    String leido = new MultiFormatReader().decode(new BinaryBitmap(
        new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();
    assertEquals(QR, leido);
  }

  @Test
  void pngTrimsTheContent() throws Exception {
    BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(CodigoQrService.png(" " + QR + " ")));
    String leido = new MultiFormatReader().decode(new BinaryBitmap(
        new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();
    assertEquals(QR, leido);
  }

  @Test
  void pngRejectsInvalidContent() {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> CodigoQrService.png("cualquier cosa"));
    assertEquals(CodigoQrService.FORMATO_INVALIDO, e.getMessage());
  }
}
