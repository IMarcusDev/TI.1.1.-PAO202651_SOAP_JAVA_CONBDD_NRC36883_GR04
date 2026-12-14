package ec.edu.monster.controladores;

import static ec.edu.monster.controladores.BancoEnMemoria.ANULADA;
import static ec.edu.monster.controladores.BancoEnMemoria.EMPLEADO;
import static ec.edu.monster.controladores.BancoEnMemoria.EUR;
import static ec.edu.monster.controladores.BancoEnMemoria.JPY;
import static ec.edu.monster.controladores.BancoEnMemoria.RUB;
import static ec.edu.monster.controladores.BancoEnMemoria.USD;
import static ec.edu.monster.controladores.BancoEnMemoria.USD_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.CotizacionResponseDTO;
import ec.edu.monster.modelos.dto.MovimientoDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.CachedExchangeRateProvider;
import ec.edu.monster.servicios.ExchangeRateProvider;
import ec.edu.monster.servicios.FrankfurterProvider;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

// revisado y aprobado por Marcos Escobar
/**
 * Mantenimiento multimoneda (RQF-003.1, RQF-005, ECUD3 y ECUD5): transferencias entre cuentas
 * de distinta moneda, cotización y reglas de JPY, con el banco en memoria y tasas falsas.
 */
class MovimientoControllerTest {
  private static final Sesion EMPLEADO_SESION = new Sesion(Sesion.EMPLEADO, EMPLEADO);

  private BancoEnMemoria banco;
  private BancoEnMemoria.TasasFalsas tasas;

  @BeforeEach
  void preparar() {
    banco = new BancoEnMemoria().instalar();
    tasas = new BancoEnMemoria.TasasFalsas();
    ConversionController.setProveedor(tasas);
  }

  @AfterEach
  void restaurar() {
    BancoEnMemoria.desinstalar();
    ConversionController.setProveedor(new CachedExchangeRateProvider(new FrankfurterProvider()));
  }

  private static Sesion cliente(String cuenta) {
    return new Sesion(Sesion.CLIENTE, cuenta);
  }

  private static void assertMensaje(String esperado, Executable accion) {
    Exception e = assertThrows(Exception.class, accion);
    assertEquals(esperado, e.getMessage());
  }

  private Movimiento transferir(Sesion sesion, String origen, String destino, String importe, String clave)
    throws Exception {
    return MovimientoController.registrar(sesion, "TRANSFERENCIA", origen, destino, new BigDecimal(importe), clave);
  }

  // --- Transferencias con conversión

  @Test
  void usdAEurDebitaDolaresYAcreditaEuros() throws Exception {
    Movimiento m = transferir(cliente(USD), USD, EUR, "20", null);

    assertEquals(460.00, banco.saldo(USD), 0.001);
    assertEquals(284.50, banco.saldo(EUR), 0.001);
    assertEquals(460.00, m.getNuevoSaldo(), 0.001);
    assertEquals(20.0, banco.movimientos.get(0).getValor(), 0.001);

    assertEquals(1, banco.conversiones.size());
    Conversion c = banco.conversiones.get(0);
    assertEquals("USD", c.getMonedaOrigen());
    assertEquals("EUR", c.getMonedaDestino());
    assertEquals(new BigDecimal("20.00"), c.getImporteOrigen());
    assertEquals(new BigDecimal("17.25"), c.getImporteConvertido());
    assertEquals(Integer.parseInt(m.getId()), c.getIdMovimiento());
  }

  @Test
  void eurAJpyRedondeaElYenSinDecimales() throws Exception {
    // 10,55 × 174,47 = 1840,6585 → 1841 JPY
    transferir(cliente(EUR), EUR, JPY, "10.55", null);

    assertEquals(256.70, banco.saldo(EUR), 0.001);
    assertEquals(31841, banco.saldo(JPY), 0.001);
    assertEquals(new BigDecimal("1841"), banco.conversiones.get(0).getImporteConvertido());
  }

  @Test
  void jpyAUsdAcreditaDolaresConDosDecimales() throws Exception {
    transferir(cliente(JPY), JPY, USD, "1000", null);

    assertEquals(29000, banco.saldo(JPY), 0.001);
    assertEquals(486.40, banco.saldo(USD), 0.001);
    assertEquals(new BigDecimal("6.40"), banco.conversiones.get(0).getImporteConvertido());
  }

  @Test
  void mismaMonedaNoConvierteNiPideTasa() throws Exception {
    Movimiento m = transferir(cliente(USD), USD, USD_2, "50", null);

    assertEquals(430.00, banco.saldo(USD), 0.001);
    assertEquals(550.00, banco.saldo(USD_2), 0.001);
    assertNull(m.getConversion());
    assertTrue(banco.conversiones.isEmpty());
    assertEquals(0, tasas.llamadas);
  }

  @Test
  void sinTasaNoSeRegistraNada() {
    tasas.error = "Connection refused";

    assertMensaje(ExchangeRateProvider.TASA_NO_DISPONIBLE, () -> transferir(cliente(USD), USD, EUR, "20", null));
    assertEquals(480.00, banco.saldo(USD), 0.001);
    assertEquals(267.25, banco.saldo(EUR), 0.001);
    assertTrue(banco.movimientos.isEmpty());
    assertTrue(banco.conversiones.isEmpty());
  }

  @Test
  void equivalenteQueRedondeaACeroSeRechaza() {
    // 0,01 RUB × 0,012104 = 0,00012 USD → 0,00
    assertMensaje(MovimientoController.IMPORTE_INVALIDO, () -> transferir(cliente(RUB), RUB, USD, "0.01", null));
    assertTrue(banco.movimientos.isEmpty());
  }

  @Test
  void laOperacionHeredadaTambienConvierte() throws Exception {
    Movimiento m = MovimientoController.registerTransferencia(new Movimiento("0", "TRANSFERENCIA", USD, EUR, 20));

    assertEquals(460.00, banco.saldo(USD), 0.001);
    assertEquals(284.50, banco.saldo(EUR), 0.001);
    assertEquals(new BigDecimal("17.25"), m.getConversion().getImporteConvertido());
  }

  @Test
  void elEmpleadoTransfiereConLaClaveDeLaCuenta() throws Exception {
    transferir(EMPLEADO_SESION, USD, EUR, "20", "777777");
    assertEquals(284.50, banco.saldo(EUR), 0.001);
  }

  // --- JPY sin decimales

  @Test
  void jpyConDecimalesSeRechazaEnLaTransferencia() {
    assertMensaje(MovimientoController.IMPORTE_JPY, () -> transferir(cliente(JPY), JPY, USD, "10.50", null));
    assertEquals(0, tasas.llamadas);
  }

  @Test
  void jpyConDecimalesSeRechazaEnDepositoYRetiro() {
    assertMensaje(MovimientoController.IMPORTE_JPY, () -> MovimientoController.registrar(
      EMPLEADO_SESION, "DEPOSITO", JPY, null, new BigDecimal("100.5"), null));
    assertMensaje(MovimientoController.IMPORTE_JPY, () -> MovimientoController.registrar(
      cliente(JPY), "RETIRO", JPY, null, new BigDecimal("0.10"), null));
    assertEquals(30000, banco.saldo(JPY), 0.001);
  }

  @Test
  void jpyEnteroConCerosDecimalesSeAcepta() throws Exception {
    Movimiento m = MovimientoController.registrar(
      EMPLEADO_SESION, "DEPOSITO", JPY, null, new BigDecimal("1000.00"), null);
    assertEquals(31000, m.getNuevoSaldo(), 0.001);
  }

  @Test
  void laOperacionHeredadaRechazaJpyConDecimales() {
    assertMensaje(MovimientoController.IMPORTE_JPY, () ->
      MovimientoController.registerRetiro(new Movimiento("0", "RETIRO", JPY, null, 0.5)));
  }

  // --- Orden de validación (RQF-005)

  @Test
  void laReglaDeJpyVaAntesQueLaClave() {
    assertMensaje(MovimientoController.IMPORTE_JPY, () -> transferir(EMPLEADO_SESION, JPY, USD, "10.5", "malaclave"));
  }

  @Test
  void laClaveVaAntesQueElSaldo() {
    assertMensaje(MovimientoController.CLAVE_INCORRECTA, () -> transferir(EMPLEADO_SESION, USD, EUR, "9999", "000000"));
  }

  @Test
  void elSaldoVaAntesQueLaCuentaDestino() {
    assertMensaje(MovimientoController.SALDO_INSUFICIENTE, () -> transferir(cliente(USD), USD, "99999999", "9999", null));
  }

  @Test
  void cuentaDestinoAnuladaSeRechazaSinPedirTasa() {
    assertMensaje(MovimientoController.DESTINO_INACTIVO, () -> transferir(cliente(USD), USD, ANULADA, "5", null));
    assertEquals(0, tasas.llamadas);
  }

  // --- cotizarTransferencia

  @Test
  void cotizarConMonedasDistintasNoEscribe() throws Exception {
    MovimientoController.Cotizacion c = MovimientoController.cotizar(cliente(USD), USD, EUR, new BigDecimal("20"));

    assertTrue(c.conConversion());
    assertEquals("USD", c.monedaOrigen());
    assertEquals("EUR", c.monedaDestino());
    assertEquals(new BigDecimal("17.25"), c.importeConvertido());
    assertEquals(480.00, banco.saldo(USD), 0.001);
    assertTrue(banco.movimientos.isEmpty());
    assertTrue(banco.conversiones.isEmpty());
    assertEquals(0, banco.commits);
  }

  @Test
  void cotizarConLaMismaMonedaDevuelveElMismoImporte() throws Exception {
    MovimientoController.Cotizacion c = MovimientoController.cotizar(cliente(USD), USD, USD_2, new BigDecimal("50"));

    assertFalse(c.conConversion());
    assertEquals("USD", c.monedaOrigen());
    assertEquals("USD", c.monedaDestino());
    assertEquals(0, new BigDecimal("50").compareTo(c.importeConvertido()));
    assertEquals(0, tasas.llamadas);
  }

  @Test
  void cotizarNoPideClaveAlEmpleado() throws Exception {
    MovimientoController.Cotizacion c = MovimientoController.cotizar(EMPLEADO_SESION, EUR, JPY, new BigDecimal("10.55"));
    assertEquals(new BigDecimal("1841"), c.importeConvertido());
  }

  @Test
  void cotizarAplicaLasMismasReglas() {
    assertMensaje(MovimientoController.TOKEN_INVALIDO, () -> MovimientoController.cotizar(null, USD, EUR, BigDecimal.ONE));
    assertMensaje(MovimientoController.NO_PERMITIDA,
      () -> MovimientoController.cotizar(cliente(USD), EUR, USD, BigDecimal.ONE));
    assertMensaje(MovimientoController.SALDO_INSUFICIENTE,
      () -> MovimientoController.cotizar(cliente(USD), USD, EUR, new BigDecimal("480.01")));
    assertMensaje(MovimientoController.CUENTAS_IGUALES,
      () -> MovimientoController.cotizar(cliente(USD), USD, USD, BigDecimal.ONE));
  }

  @Test
  void respuestaDeLaCotizacion() throws Exception {
    CotizacionResponseDTO dto = CotizacionResponseDTO.desde(
      MovimientoController.cotizar(cliente(USD), USD, EUR, new BigDecimal("20"))
    );

    assertEquals(EstadosEnum.OK, dto.getEstado());
    assertEquals(MovimientoController.COTIZACION_OK, dto.getMensaje());
    assertEquals(Boolean.TRUE, dto.getConversion());
    assertEquals(new BigDecimal("0.8625"), dto.getTasa());
    assertEquals("2026-12-13", dto.getFechaTasa());
    assertEquals(new BigDecimal("17.25"), dto.getImporteConvertido());

    CotizacionResponseDTO igual = CotizacionResponseDTO.desde(
      MovimientoController.cotizar(cliente(USD), USD, USD_2, new BigDecimal("50"))
    );
    assertEquals(Boolean.FALSE, igual.getConversion());
    assertNull(igual.getTasa());
    assertEquals(0, new BigDecimal("50").compareTo(igual.getImporteConvertido()));
  }

  // --- consultarMovimientos desde las dos cuentas

  @Test
  void elMovimientoSeVeEnLaMonedaDeCadaCuenta() throws Exception {
    transferir(cliente(USD), USD, EUR, "20", null);

    MovimientoDTO desdeOrigen = MovimientoDTO.desde(MovimientoController.getMovimientosByUserId(USD).get(0), USD);
    MovimientoDTO desdeDestino = MovimientoDTO.desde(MovimientoController.getMovimientosByUserId(EUR).get(0), EUR);

    assertEquals("SALIDA", desdeOrigen.getAccion());
    assertEquals(new BigDecimal("20.00"), desdeOrigen.getImporte());
    assertEquals("INGRESO", desdeDestino.getAccion());
    assertEquals(new BigDecimal("17.25"), desdeDestino.getImporte());
    for (MovimientoDTO dto : new MovimientoDTO[] { desdeOrigen, desdeDestino }) {
      assertEquals("USD", dto.getMonedaOrigen());
      assertEquals("EUR", dto.getMonedaDestino());
      assertEquals(new BigDecimal("20.00"), dto.getImporteOrigen());
      assertEquals(new BigDecimal("17.25"), dto.getImporteConvertido());
    }
  }
}
