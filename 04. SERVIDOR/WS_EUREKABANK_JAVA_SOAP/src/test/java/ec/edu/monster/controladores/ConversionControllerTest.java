package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.servicios.CachedExchangeRateProvider;
import ec.edu.monster.servicios.ExchangeRateProvider;
import ec.edu.monster.servicios.FrankfurterProvider;
import ec.edu.monster.servicios.TasaCambio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

// revisado y aprobado por Marcos Escobar
// Reglas de RQF-010/011 y de la transferencia con conversión que no necesitan la base:
// el proveedor de tasas es falso y las validaciones fallan antes de abrir una conexión.
class ConversionControllerTest {
  private static final Sesion EMPLEADO = new Sesion(Sesion.EMPLEADO, "E0000001");
  private static final Sesion CLIENTE = new Sesion(Sesion.CLIENTE, "00100001");
  private static final TasaCambio EUR = new TasaCambio(
    "EUR", new BigDecimal("0.8625"), LocalDate.of(2026, 12, 11), "Frankfurter"
  );

  /** Proveedor falso: devuelve una tasa fija, o falla con el mensaje indicado. */
  private static class ProveedorFalso implements ExchangeRateProvider {
    int llamadas = 0;
    TasaCambio tasa = EUR;
    String error = null;

    @Override
    public TasaCambio obtenerTasa(String moneda) throws Exception {
      llamadas++;
      if (error != null)
        throw new Exception(error);
      return tasa;
    }
  }

  private final ProveedorFalso falso = new ProveedorFalso();

  {
    ConversionController.setProveedor(falso);
  }

  @AfterEach
  void restaurar() {
    ConversionController.setProveedor(new CachedExchangeRateProvider(new FrankfurterProvider()));
  }

  private static void assertMensaje(String esperado, Executable accion) {
    Exception e = assertThrows(Exception.class, accion);
    assertEquals(esperado, e.getMessage());
  }

  // --- Monedas

  @Test
  void listaLasOchoMonedasAdmitidasEnOrden() {
    assertEquals(
      List.of("EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY"),
      List.copyOf(ConversionController.listarMonedas().keySet())
    );
  }

  @Test
  void monedaAdmitidaSeNormaliza() throws Exception {
    assertEquals("EUR", ConversionController.validarMoneda(" eur "));
  }

  @Test
  void monedaFueraDeLaListaNoSeAdmite() {
    for (String moneda : new String[] { "USD", "XYZ", "", null })
      assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> ConversionController.validarMoneda(moneda));
  }

  // --- Saldo

  @Test
  void importeIgualAlSaldoSePermite() {
    assertDoesNotThrow(() -> ConversionController.validarSaldo(new BigDecimal("500.00"), new BigDecimal("500.00")));
  }

  @Test
  void importeMayorAlSaldoNoSePermite() {
    assertMensaje(ConversionController.IMPORTE_SUPERA_SALDO,
      () -> ConversionController.validarSaldo(new BigDecimal("500.01"), new BigDecimal("500.00")));
  }

  // --- Cálculo

  @Test
  void ejemploDelErs() {
    Conversion c = ConversionController.calcular(new BigDecimal("20.00"), EUR);

    assertEquals("USD", c.getMonedaOrigen());
    assertEquals("EUR", c.getMonedaDestino());
    assertEquals(new BigDecimal("20.00"), c.getImporteOrigen());
    assertEquals(new BigDecimal("17.25"), c.getImporteConvertido());
    assertEquals(LocalDate.of(2026, 12, 11), c.getFechaTasa());
    assertEquals("Frankfurter", c.getProveedor());
  }

  @Test
  void elEquivalenteSeRedondeaADosDecimales() {
    TasaCambio tasa = new TasaCambio("EUR", new BigDecimal("0.92404"), LocalDate.of(2026, 12, 12), "Frankfurter");
    assertEquals(new BigDecimal("9.24"), ConversionController.calcular(new BigDecimal("10"), tasa).getImporteConvertido());
    assertEquals(new BigDecimal("0.01"),
      ConversionController.calcular(new BigDecimal("0.01"), tasa).getImporteConvertido());
  }

  @Test
  void monedasConTasaAltaTambienDanDosDecimales() {
    TasaCambio yen = new TasaCambio("JPY", new BigDecimal("155.785"), LocalDate.of(2026, 12, 12), "Frankfurter");
    assertEquals(new BigDecimal("3115.70"),
      ConversionController.calcular(new BigDecimal("20.00"), yen).getImporteConvertido());
  }

  // --- Tasa

  @Test
  void unaFallaDelProveedorDaElMensajeDelEcud() {
    falso.error = "Connection refused";
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("EUR"));
  }

  @Test
  void monedaRechazadaPorElProveedorSeInformaTalCual() {
    falso.error = ExchangeRateProvider.MONEDA_NO_ADMITIDA;
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> ConversionController.obtenerTasa("EUR"));
  }

  @Test
  void unaTasaInvalidaNoSeUsa() {
    falso.tasa = new TasaCambio("EUR", BigDecimal.ZERO, LocalDate.of(2026, 12, 11), "Frankfurter");
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("EUR"));
    falso.tasa = null;
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("EUR"));
  }

  // --- convertirMonto: validaciones previas a la base

  @Test
  void convertirSinSesionEsTokenInvalido() {
    assertMensaje(MovimientoController.TOKEN_INVALIDO,
      () -> ConversionController.convertirMonto(null, "00100001", new BigDecimal("20"), "EUR"));
  }

  @Test
  void clienteSoloConvierteDesdeSuCuenta() {
    assertMensaje(MovimientoController.NO_PERMITIDA,
      () -> ConversionController.convertirMonto(CLIENTE, "00100002", new BigDecimal("20"), "EUR"));
  }

  @Test
  void convertirConImporteInvalido() {
    for (String importe : new String[] { "0", "-5", "10.123" })
      assertMensaje(MovimientoController.IMPORTE_INVALIDO,
        () -> ConversionController.convertirMonto(EMPLEADO, "00100001", new BigDecimal(importe), "EUR"));
    assertMensaje(MovimientoController.IMPORTE_INVALIDO,
      () -> ConversionController.convertirMonto(EMPLEADO, "00100001", null, "EUR"));
    assertEquals(0, falso.llamadas);
  }

  // --- registrarTransferenciaConversion: sin tasa ni datos válidos no se abre la transacción

  @Test
  void transferenciaConversionSinSesion() {
    assertMensaje(MovimientoController.TOKEN_INVALIDO, () -> MovimientoController.registrarConConversion(
      null, "00100001", "00100002", new BigDecimal("20"), "123456", "EUR"));
  }

  @Test
  void clienteNoTransfiereDesdeOtraCuenta() {
    assertMensaje(MovimientoController.NO_PERMITIDA, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100002", "00100001", new BigDecimal("20"), "654321", "EUR"));
  }

  @Test
  void cuentasIgualesSeRechazanSinConsultarLaTasa() {
    assertMensaje(MovimientoController.CUENTAS_IGUALES, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100001", "00100001", new BigDecimal("20"), "123456", "EUR"));
    assertEquals(0, falso.llamadas);
  }

  @Test
  void sinCuentaDestinoSeRechaza() {
    assertMensaje(MovimientoController.DESTINO_NO_EXISTE, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100001", " ", new BigDecimal("20"), "123456", "EUR"));
  }

  @Test
  void monedaNoAdmitidaSinConsultarLaTasa() {
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100001", "00100002", new BigDecimal("20"), "123456", "USD"));
    assertEquals(0, falso.llamadas);
  }

  @Test
  void sinTasaNoSeRegistraLaTransferencia() {
    falso.error = "timeout";
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100001", "00100002", new BigDecimal("20"), "123456", "EUR"));
    assertEquals(1, falso.llamadas);
  }

  @Test
  void importeInvalidoEnTransferenciaConversion() {
    assertMensaje(MovimientoController.IMPORTE_INVALIDO, () -> MovimientoController.registrarConConversion(
      CLIENTE, "00100001", "00100002", new BigDecimal("1.999"), "123456", "EUR"));
  }
}
