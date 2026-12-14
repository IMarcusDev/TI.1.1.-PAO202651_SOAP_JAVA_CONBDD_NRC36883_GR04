package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Sesion;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class PagoQrControllerTest {
  private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 8, 10, 0);
  private static final Sesion EMPLEADO = new Sesion(Sesion.EMPLEADO, "E0000001");
  private static final Sesion CLIENTE = new Sesion(Sesion.CLIENTE, "00100001");

  private static void assertMensaje(String esperado, Executable accion) {
    Exception e = assertThrows(Exception.class, accion);
    assertEquals(esperado, e.getMessage());
  }

  private static CodigoQr qr(String estado, LocalDateTime expiracion) {
    return new CodigoQr(1, 1, "a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0", estado, AHORA.minusDays(10), expiracion);
  }

  private static Establecimiento comercio(String estado) {
    return new Establecimiento(
      1, "Supermercado TuMonster", "1790012345001", "Sangolqui", null, null, "00900001", estado, "E0000001",
      AHORA.minusDays(10), null
    );
  }

  private static Pago pago(String cuentaOrigen, String estado) {
    return new Pago(
      1, "PQR-20261208-00000042", cuentaOrigen, 1, "Supermercado TuMonster", "1790012345001", "00900001", 1,
      new BigDecimal("10.50"), "USD", estado, "clave-1", 42, AHORA, null, null, null, null
    );
  }

  // --- Perfiles

  @Test
  void empleadoAutorizadoParaOperacionesDeEmpleado() {
    assertDoesNotThrow(() -> PagoQrController.autorizarEmpleado(EMPLEADO));
  }

  @Test
  void clienteNoPuedeHacerOperacionesDeEmpleado() {
    assertMensaje(MovimientoController.NO_PERMITIDA, () -> PagoQrController.autorizarEmpleado(CLIENTE));
  }

  @Test
  void sinSesionNoHayOperacionDeEmpleado() {
    assertMensaje(MovimientoController.TOKEN_INVALIDO, () -> PagoQrController.autorizarEmpleado(null));
  }

  @Test
  void clienteAutorizadoParaPagar() {
    assertDoesNotThrow(() -> PagoQrController.autorizarCliente(CLIENTE));
  }

  @Test
  void empleadoNoPuedePagar() {
    assertMensaje(MovimientoController.NO_PERMITIDA, () -> PagoQrController.autorizarCliente(EMPLEADO));
  }

  @Test
  void sinSesionNoSePuedePagar() {
    assertMensaje(MovimientoController.TOKEN_INVALIDO, () -> PagoQrController.autorizarCliente(null));
  }

  // --- Validación del QR (QR01 a QR04 y QR11)

  @Test
  void qr01QrActivoSinExpiracionDeComercioActivoEsValido() {
    assertDoesNotThrow(() -> PagoQrController.validarQr(qr("ACTIVO", null), comercio("ACTIVO"), AHORA));
  }

  @Test
  void qrActivoConExpiracionFuturaEsValido() {
    assertDoesNotThrow(() -> PagoQrController.validarQr(qr("ACTIVO", AHORA.plusSeconds(1)), comercio("ACTIVO"), AHORA));
  }

  @Test
  void qr02QrInexistenteSeRechaza() {
    assertMensaje("El código QR no existe", () -> PagoQrController.validarQr(null, null, AHORA));
  }

  @Test
  void qr03QrInactivoSeRechaza() {
    assertMensaje(
      "El código QR no se encuentra activo",
      () -> PagoQrController.validarQr(qr("INACTIVO", null), comercio("ACTIVO"), AHORA)
    );
  }

  @Test
  void qr04QrExpiradoSeRechaza() {
    assertMensaje(
      "El código QR ha expirado",
      () -> PagoQrController.validarQr(qr("ACTIVO", AHORA.minusDays(1)), comercio("ACTIVO"), AHORA)
    );
  }

  @Test
  void qrQueExpiraJustoAhoraYaEstaExpirado() {
    assertMensaje(
      "El código QR ha expirado",
      () -> PagoQrController.validarQr(qr("ACTIVO", AHORA), comercio("ACTIVO"), AHORA)
    );
  }

  @Test
  void qr11ComercioInactivoSeRechaza() {
    assertMensaje(
      "El establecimiento no se encuentra activo",
      () -> PagoQrController.validarQr(qr("ACTIVO", null), comercio("INACTIVO"), AHORA)
    );
  }

  @Test
  void qr11ComercioInexistenteSeRechaza() {
    assertMensaje(
      "El establecimiento no se encuentra activo",
      () -> PagoQrController.validarQr(qr("ACTIVO", null), null, AHORA)
    );
  }

  // --- Datos del establecimiento

  @Test
  void datosCompletosDelEstablecimientoSonValidos() {
    assertDoesNotThrow(() -> PagoQrController.validarDatosEstablecimiento(
      "Supermercado TuMonster", "1790012345001", "Sangolqui", "022345678", "ventas@tumonster.ec", "00900001"
    ));
  }

  @Test
  void telefonoYCorreoSonOpcionales() {
    assertDoesNotThrow(() -> PagoQrController.validarDatosEstablecimiento(
      "Supermercado TuMonster", "1790012345001", "Sangolqui", null, " ", "00900001"
    ));
  }

  @Test
  void camposObligatoriosDelEstablecimiento() {
    assertMensaje("El campo nombre es obligatorio", () -> PagoQrController.validarDatosEstablecimiento(
      " ", "1790012345001", "Sangolqui", null, null, "00900001"));
    assertMensaje("El campo RUC es obligatorio", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", null, "Sangolqui", null, null, "00900001"));
    assertMensaje("El campo dirección es obligatorio", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "1790012345001", "", null, null, "00900001"));
    assertMensaje("El campo cuenta receptora es obligatorio", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "1790012345001", "Sangolqui", null, null, null));
  }

  @Test
  void rucDebeTenerTreceDigitos() {
    assertMensaje("El RUC debe tener 13 dígitos", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "179001234500", "Sangolqui", null, null, "00900001"));
    assertMensaje("El RUC debe tener 13 dígitos", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "17900123450A1", "Sangolqui", null, null, "00900001"));
  }

  @Test
  void camposLargosSeRechazan() {
    assertMensaje("El campo nombre supera los 120 caracteres", () -> PagoQrController.validarDatosEstablecimiento(
      "x".repeat(121), "1790012345001", "Sangolqui", null, null, "00900001"));
    assertMensaje("El campo dirección supera los 200 caracteres", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "1790012345001", "x".repeat(201), null, null, "00900001"));
    assertMensaje("El campo teléfono supera los 20 caracteres", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "1790012345001", "Sangolqui", "1".repeat(21), null, "00900001"));
  }

  @Test
  void correoConFormatoInvalidoSeRechaza() {
    assertMensaje("El correo electrónico no es válido", () -> PagoQrController.validarDatosEstablecimiento(
      "Tienda", "1790012345001", "Sangolqui", null, "sin-arroba", "00900001"));
  }

  // --- Pago

  @Test
  void claveDeIdempotenciaValida() {
    assertDoesNotThrow(() -> PagoQrController.validarClaveIdempotencia("b6c1d2e3-0000-4000-8000-000000000001"));
    assertDoesNotThrow(() -> PagoQrController.validarClaveIdempotencia("x".repeat(64)));
  }

  @Test
  void claveDeIdempotenciaVaciaOLargaSeRechaza() {
    String mensaje = "La clave de idempotencia es obligatoria y debe tener como máximo 64 caracteres";
    assertMensaje(mensaje, () -> PagoQrController.validarClaveIdempotencia(null));
    assertMensaje(mensaje, () -> PagoQrController.validarClaveIdempotencia("  "));
    assertMensaje(mensaje, () -> PagoQrController.validarClaveIdempotencia("x".repeat(65)));
  }

  @Test
  void qr07CuentaPropiaDistintaDeLaDelComercioEsValida() {
    assertDoesNotThrow(() -> PagoQrController.validarCuentaOrigen("00100001", "00900001"));
  }

  @Test
  void elComercioNoPuedePagarseASiMismo() {
    assertMensaje(
      "La cuenta de origen no puede ser la cuenta receptora del establecimiento",
      () -> PagoQrController.validarCuentaOrigen("00900001", "00900001")
    );
  }

  @Test
  void qr06ImporteNegativoOCeroSeRechaza() {
    // pagarQr valida el importe con la misma regla de los demás movimientos.
    assertMensaje(MovimientoController.IMPORTE_INVALIDO, () -> MovimientoController.validarImporte(new BigDecimal("-5")));
    assertMensaje(MovimientoController.IMPORTE_INVALIDO, () -> MovimientoController.validarImporte(BigDecimal.ZERO));
    assertMensaje(MovimientoController.IMPORTE_INVALIDO, () -> MovimientoController.validarImporte(new BigDecimal("1.005")));
    assertDoesNotThrow(() -> MovimientoController.validarImporte(new BigDecimal("10.50")));
  }

  // --- Historial y comprobante

  @Test
  void clienteSiempreVeSuPropioHistorial() {
    assertEquals("00100001", PagoQrController.cuentaHistorial(CLIENTE, "00100002"));
    assertEquals("00100001", PagoQrController.cuentaHistorial(CLIENTE, null));
  }

  @Test
  void empleadoVeLaCuentaIndicadaOTodasSiEstaVacia() {
    assertEquals("00100002", PagoQrController.cuentaHistorial(EMPLEADO, " 00100002 "));
    assertNull(PagoQrController.cuentaHistorial(EMPLEADO, " "));
    assertNull(PagoQrController.cuentaHistorial(EMPLEADO, null));
  }

  @Test
  void clienteVeElComprobanteDeSuPago() {
    assertDoesNotThrow(() -> PagoQrController.validarAccesoPago(CLIENTE, pago("00100001", Pago.PAGADO)));
  }

  @Test
  void clienteNoVeElComprobanteDeOtraCuenta() {
    assertMensaje("El pago no existe", () -> PagoQrController.validarAccesoPago(CLIENTE, pago("00100002", Pago.PAGADO)));
  }

  @Test
  void empleadoVeCualquierComprobante() {
    assertDoesNotThrow(() -> PagoQrController.validarAccesoPago(EMPLEADO, pago("00100002", Pago.PAGADO)));
  }

  @Test
  void comprobanteInexistente() {
    assertMensaje("El pago no existe", () -> PagoQrController.validarAccesoPago(EMPLEADO, null));
  }

  // --- Anulación

  @Test
  void pagoPagadoSePuedeAnular() {
    assertDoesNotThrow(() -> PagoQrController.validarAnulable(pago("00100001", Pago.PAGADO)));
  }

  @Test
  void pagoAnuladoNoSeAnulaDosVeces() {
    assertMensaje("El pago ya fue anulado", () -> PagoQrController.validarAnulable(pago("00100001", Pago.ANULADO)));
  }

  @Test
  void pagoEnOtroEstadoNoSeAnula() {
    assertMensaje(
      "Solo se puede anular un pago en estado PAGADO",
      () -> PagoQrController.validarAnulable(pago("00100001", "PENDIENTE"))
    );
  }

  @Test
  void anularPagoInexistente() {
    assertMensaje("El pago no existe", () -> PagoQrController.validarAnulable(null));
  }

  @Test
  void motivoDeAnulacionObligatorio() {
    String mensaje = "El motivo de la anulación es obligatorio y debe tener como máximo 200 caracteres";
    assertMensaje(mensaje, () -> PagoQrController.validarMotivo(null));
    assertMensaje(mensaje, () -> PagoQrController.validarMotivo("   "));
    assertMensaje(mensaje, () -> PagoQrController.validarMotivo("x".repeat(201)));
    assertDoesNotThrow(() -> PagoQrController.validarMotivo("Cobro duplicado"));
  }

  // --- Solo USD (mantenimiento multimoneda), con el banco en memoria
  // revisado y aprobado por Marcos Escobar

  @Test
  void pagoConQrDesdeUnaCuentaEnEurSeRechaza() {
    new BancoEnMemoria().instalar();
    try {
      assertMensaje(PagoQrController.QR_SOLO_USD, () -> PagoQrController.pagarQr(
        new Sesion(Sesion.CLIENTE, BancoEnMemoria.EUR), "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
        new BigDecimal("5"), "clave-eur"));
    } finally {
      BancoEnMemoria.desinstalar();
    }
  }

  @Test
  void laReglaDeUsdVaAntesQueElImporte() {
    new BancoEnMemoria().instalar();
    try {
      assertMensaje(PagoQrController.QR_SOLO_USD, () -> PagoQrController.pagarQr(
        new Sesion(Sesion.CLIENTE, BancoEnMemoria.JPY), "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0",
        new BigDecimal("-1"), null));
    } finally {
      BancoEnMemoria.desinstalar();
    }
  }

  @Test
  void establecimientoConCuentaReceptoraEnEurSeRechaza() {
    BancoEnMemoria banco = new BancoEnMemoria().instalar();
    try {
      assertMensaje(PagoQrController.CUENTA_NO_USD, () -> PagoQrController.registrarEstablecimiento(
        EMPLEADO, "Panadería Monstruo", "1790012345999", "Sangolquí", null, null, BancoEnMemoria.EUR));
      assertEquals(1, banco.rollbacks);
    } finally {
      BancoEnMemoria.desinstalar();
    }
  }
}
