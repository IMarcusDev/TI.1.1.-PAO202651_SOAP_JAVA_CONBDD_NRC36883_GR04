package ec.edu.monster.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CodigoQrServiceTest {
  private static final String TOKEN = "a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

  @Test
  void contenidoUsaElFormatoDelTaller() {
    assertEquals("EUREKABANK|PAY|" + TOKEN, CodigoQrService.contenido(TOKEN));
  }

  @Test
  void extraeElTokenDeUnContenidoValido() throws Exception {
    assertEquals(TOKEN, CodigoQrService.extraerToken("EUREKABANK|PAY|" + TOKEN));
  }

  @Test
  void ignoraEspaciosYNormalizaElTokenAMinusculas() throws Exception {
    assertEquals(TOKEN, CodigoQrService.extraerToken("  EUREKABANK|PAY|" + TOKEN.toUpperCase() + "\n"));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {
    "   ",
    "a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
    "EUREKABANK|PAY|",
    "EUREKABANK|PAY|no-es-un-uuid",
    "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d",
    "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0|00100001",
    "OTROBANCO|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
    "EUREKABANK|PAGO|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
    "eurekabank|pay|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
    "EUREKABANK|PAY|g3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"
  })
  void rechazaContenidosConFormatoInvalido(String contenido) {
    Exception e = assertThrows(Exception.class, () -> CodigoQrService.extraerToken(contenido));
    assertEquals("El código QR no tiene un formato válido", e.getMessage());
  }

  @Test
  void nuevoTokenEsUnUuidValidoYUnico() throws Exception {
    String token = CodigoQrService.nuevoToken();

    assertEquals(token, CodigoQrService.extraerToken(CodigoQrService.contenido(token)));
    assertEquals(36, token.length());
    assertNotEquals(token, CodigoQrService.nuevoToken());
  }

  @Test
  void referenciaLlevaFechaYNumeroDeMovimientoConCeros() {
    assertEquals("PQR-20261208-00000042", CodigoQrService.referencia(LocalDate.of(2026, 12, 8), 42));
  }

  @Test
  void referenciaAdmiteNumerosDeMasDeOchoDigitos() {
    assertEquals("PQR-20270101-123456789", CodigoQrService.referencia(LocalDate.of(2027, 1, 1), 123456789));
  }

  @Test
  void referenciaCabeEnLaColumna() {
    assertTrue(CodigoQrService.referencia(LocalDate.of(2026, 12, 8), Integer.MAX_VALUE).length() <= 50);
  }
}
