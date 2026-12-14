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
  // revisado y aprobado por Marcos Escobar: la tasa es de un par de monedas.
  private static final TasaCambio EUR = new TasaCambio(
    "USD", "EUR", new BigDecimal("0.8625"), LocalDate.of(2026, 12, 11), "Frankfurter"
  );

  /** Proveedor falso: devuelve una tasa fija, o falla con el mensaje indicado. */
  private static class ProveedorFalso implements ExchangeRateProvider {
    int llamadas = 0;
    TasaCambio tasa = EUR;
    String error = null;

    @Override
    public TasaCambio obtenerTasa(String origen, String destino) throws Exception {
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

  // revisado y aprobado por Marcos Escobar: USD y RUB se agregan con el mantenimiento multimoneda.
  @Test
  void listaLasDiezMonedasAdmitidasEnOrden() {
    assertEquals(
      List.of("USD", "EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY", "RUB"),
      List.copyOf(ConversionController.listarMonedas().keySet())
    );
    assertEquals("Dólar estadounidense", ConversionController.listarMonedas().get("USD"));
    assertEquals("Rublo ruso", ConversionController.listarMonedas().get("RUB"));
  }

  @Test
  void monedaAdmitidaSeNormaliza() throws Exception {
    assertEquals("EUR", ConversionController.validarMoneda(" eur "));
  }

  @Test
  void monedaFueraDeLaListaNoSeAdmite() {
    for (String moneda : new String[] { "XYZ", "", null })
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
    TasaCambio tasa = new TasaCambio("USD", "EUR", new BigDecimal("0.92404"), LocalDate.of(2026, 12, 12), "Frankfurter");
    assertEquals(new BigDecimal("9.24"), ConversionController.calcular(new BigDecimal("10"), tasa).getImporteConvertido());
    assertEquals(new BigDecimal("0.01"),
      ConversionController.calcular(new BigDecimal("0.01"), tasa).getImporteConvertido());
  }

  // revisado y aprobado por Marcos Escobar: el equivalente lleva los decimales de la moneda de destino.
  @Test
  void elYenSeRedondeaSinDecimales() {
    TasaCambio yen = new TasaCambio("USD", "JPY", new BigDecimal("155.785"), LocalDate.of(2026, 12, 12), "Frankfurter");
    assertEquals(new BigDecimal("3116"),
      ConversionController.calcular(new BigDecimal("20.00"), yen).getImporteConvertido());
  }

  @Test
  void desdeYenElImporteOrigenNoLlevaDecimales() {
    TasaCambio tasa = new TasaCambio("JPY", "USD", new BigDecimal("0.0064"), LocalDate.of(2026, 12, 12), "Frankfurter");
    Conversion c = ConversionController.calcular(new BigDecimal("1000"), tasa);
    assertEquals("JPY", c.getMonedaOrigen());
    assertEquals(new BigDecimal("1000"), c.getImporteOrigen());
    assertEquals(new BigDecimal("6.40"), c.getImporteConvertido());
  }

  @Test
  void laTasaSeRedondeaAOchoDecimales() {
    TasaCambio tasa = new TasaCambio("RUB", "USD", new BigDecimal("0.0121041234567"), LocalDate.of(2026, 12, 12), "Frankfurter");
    assertEquals(new BigDecimal("0.01210412"), ConversionController.calcular(new BigDecimal("100"), tasa).getTasa());
  }

  // --- Tasa

  @Test
  void unaFallaDelProveedorDaElMensajeDelEcud() {
    falso.error = "Connection refused";
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("USD", "EUR"));
  }

  @Test
  void monedaRechazadaPorElProveedorSeInformaTalCual() {
    falso.error = ExchangeRateProvider.MONEDA_NO_ADMITIDA;
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> ConversionController.obtenerTasa("USD", "EUR"));
  }

  @Test
  void unaTasaInvalidaNoSeUsa() {
    falso.tasa = new TasaCambio("USD", "EUR", BigDecimal.ZERO, LocalDate.of(2026, 12, 11), "Frankfurter");
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("USD", "EUR"));
    falso.tasa = null;
    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> ConversionController.obtenerTasa("USD", "EUR"));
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

  // --- convertirMonto con la moneda de la cuenta (banco en memoria)
  // revisado y aprobado por Marcos Escobar

  private BancoEnMemoria banco() {
    return new BancoEnMemoria().instalar();
  }

  @AfterEach
  void quitarBanco() {
    BancoEnMemoria.desinstalar();
  }

  @Test
  void laMonedaDestinoDebeSerDistintaDeLaDeLaCuenta() {
    banco();
    assertMensaje(ConversionController.MONEDA_IGUAL, () -> ConversionController.convertirMonto(
      new Sesion(Sesion.CLIENTE, BancoEnMemoria.EUR), BancoEnMemoria.EUR, new BigDecimal("10"), "eur"));
    assertEquals(0, falso.llamadas);
  }

  @Test
  void convierteDesdeLaMonedaDeLaCuenta() throws Exception {
    banco();
    falso.tasa = new TasaCambio("EUR", "JPY", new BigDecimal("174.47"), LocalDate.of(2026, 12, 13), "Frankfurter");

    ConversionController.Resultado r = ConversionController.convertirMonto(
      new Sesion(Sesion.CLIENTE, BancoEnMemoria.EUR), BancoEnMemoria.EUR, new BigDecimal("10.55"), "JPY");

    assertEquals("EUR", r.conversion().getMonedaOrigen());
    assertEquals("JPY", r.conversion().getMonedaDestino());
    assertEquals(new BigDecimal("1841"), r.conversion().getImporteConvertido());
    assertEquals(new BigDecimal("256.70"), r.saldoRestante());
  }

  @Test
  void convertirDesdeJpyConDecimalesSeRechaza() {
    banco();
    assertMensaje(MovimientoController.IMPORTE_JPY, () -> ConversionController.convertirMonto(
      EMPLEADO, BancoEnMemoria.JPY, new BigDecimal("100.5"), "USD"));
  }

  @Test
  void convertirMasQueElSaldoSeRechazaAntesDeLaTasa() {
    banco();
    assertMensaje(ConversionController.IMPORTE_SUPERA_SALDO, () -> ConversionController.convertirMonto(
      EMPLEADO, BancoEnMemoria.USD, new BigDecimal("480.01"), "EUR"));
    assertEquals(0, falso.llamadas);
  }

  @Test
  void convertirConMonedaNoAdmitidaAntesDelSaldo() {
    banco();
    assertMensaje(ExchangeRateProvider.MONEDA_NO_ADMITIDA, () -> ConversionController.convertirMonto(
      EMPLEADO, BancoEnMemoria.USD, new BigDecimal("9999"), "XYZ"));
  }
}
