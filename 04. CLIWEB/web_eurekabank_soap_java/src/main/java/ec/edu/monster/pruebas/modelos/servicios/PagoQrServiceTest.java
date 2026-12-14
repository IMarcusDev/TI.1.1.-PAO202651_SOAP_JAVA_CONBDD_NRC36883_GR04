package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.fakes.FakeLoginWebService;
import ec.edu.monster.fakes.FakePagoQrWebService;
import ec.edu.monster.fakes.FakeSoapServer;
import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.Establecimiento;
import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.xml.ws.Endpoint;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * PagoQrService against a fake SOAP server: parameters sent, generated DTOs mapped to the
 * view models (dates as dd/MM/yyyy HH:mm, amounts as $ 0.00), server errors and server down.
 */
class PagoQrServiceTest {
  private static final String EMPLEADO = FakeLoginWebService.TOKEN;
  private static final String CLIENTE = FakeLoginWebService.TOKEN_CLIENTE;
  private static final String CLAVE = "9b1d2c3e-4f50-4a61-8b72-c3d4e5f60718";
  private final PagoQrService service = new PagoQrService();

  @Nested
  class WithServer {
    private final FakePagoQrWebService fake = new FakePagoQrWebService();
    private Endpoint server;

    @BeforeEach
    void start() {
      server = FakeSoapServer.publish("PagoQrWebService", fake);
    }

    @AfterEach
    void stop() {
      server.stop();
    }

    @Test
    void registrarEstablecimientoSendsEveryFieldAndMapsTheMerchant() {
      RegistroEstablecimiento r = service.registrarEstablecimiento(EMPLEADO, "Farmacia Sana",
          "1790099999001", "Av. Colón E4-12, Quito", "022999888", "info@sana.ec", "00100006");

      assertEquals("registrarEstablecimiento|" + EMPLEADO + "|Farmacia Sana|1790099999001|"
          + "Av. Colón E4-12, Quito|022999888|info@sana.ec|00100006", fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("Establecimiento registrado correctamente", r.mensaje());
      Establecimiento e = r.getEstablecimiento();
      assertEquals(2, e.getId());
      assertEquals("Farmacia Sana", e.getNombre());
      assertEquals("1790099999001", e.getRuc());
      assertEquals("Av. Colón E4-12, Quito", e.getDireccion());
      assertEquals("022999888", e.getTelefono());
      assertEquals("info@sana.ec", e.getCorreo());
      assertEquals("00100006", e.getCuentaReceptora());
      assertEquals("ACTIVO", e.getEstado());
      assertTrue(e.isActivo());
      assertEquals("cajero", e.getEmpleadoRegistro());
      assertEquals("08/12/2026 10:15", e.getFechaRegistro());
      assertEquals(FakePagoQrWebService.QR_NUEVO, e.getContenidoQr());
    }

    @Test
    void registrarEstablecimientoServerErrorIsReturnedAsIs() {
      RegistroEstablecimiento r = service.registrarEstablecimiento(EMPLEADO, "Otro",
          FakePagoQrWebService.RUC_DUPLICADO, "Quito", "", "", "00100007");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("Ya existe un establecimiento con ese RUC", r.mensaje());
      assertNull(r.getEstablecimiento());
    }

    @Test
    void listarEstablecimientosMapsEveryMerchant() {
      ListaEstablecimientos l = service.listarEstablecimientos(EMPLEADO);

      assertEquals("listarEstablecimientos|" + EMPLEADO, fake.lastCall);
      assertEquals(EstadosEnum.OK, l.estado());
      assertFalse(l.isSinEstablecimientos());
      assertEquals(1, l.getEstablecimientos().size());
      Establecimiento e = l.getEstablecimientos().get(0);
      assertEquals("Supermercado TuMonster", e.getNombre());
      assertEquals("01/12/2026 08:00", e.getFechaRegistro());
      assertEquals(FakePagoQrWebService.QR, e.getContenidoQr());
    }

    @Test
    void listarEstablecimientosByAClienteReturnsServerError() {
      ListaEstablecimientos l = service.listarEstablecimientos(CLIENTE);

      assertEquals(EstadosEnum.ERROR, l.estado());
      assertEquals(FakePagoQrWebService.NO_PERMITIDO, l.mensaje());
      assertTrue(l.isSinEstablecimientos());
    }

    @Test
    void consultarQrReturnsOnlyThePublicMerchantData() {
      ConsultaQr c = service.consultarQr(CLIENTE, FakePagoQrWebService.QR);

      assertEquals("consultarQr|" + CLIENTE + "|" + FakePagoQrWebService.QR, fake.lastCall);
      assertEquals(EstadosEnum.OK, c.estado());
      assertEquals("Código QR válido", c.mensaje());
      ConsultaQr.Comercio comercio = c.getComercio();
      assertEquals("Supermercado TuMonster", comercio.getNombre());
      assertEquals("1790012345001", comercio.getRuc());
      assertEquals("Av. 10 de Agosto N25-50, Quito", comercio.getDireccion());
      assertEquals(FakePagoQrWebService.QR, comercio.getContenidoQr());
    }

    @Test
    void consultarQrOfAnInactiveCodeReturnsServerError() {
      ConsultaQr c = service.consultarQr(CLIENTE, FakePagoQrWebService.QR_INACTIVO);

      assertEquals(EstadosEnum.ERROR, c.estado());
      assertEquals("El código QR no se encuentra activo", c.mensaje());
      assertNull(c.getComercio());
    }

    @Test
    void pagarQrSendsAmountAndKeyAndMapsTheReceipt() {
      ResultadoPago r = service.pagarQr(CLIENTE, FakePagoQrWebService.QR, new BigDecimal("24.50"), CLAVE);

      assertEquals("pagarQr|" + CLIENTE + "|" + FakePagoQrWebService.QR + "|24.50|" + CLAVE, fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("Pago realizado correctamente", r.mensaje());
      Pago p = r.getPago();
      assertEquals(FakePagoQrWebService.REF_PAGADO, p.getReferencia());
      assertEquals("08/12/2026 10:30", p.getFecha());
      assertEquals("Supermercado TuMonster", p.getComercio());
      assertEquals("1790012345001", p.getRuc());
      assertEquals("00100001", p.getCuentaOrigen());
      assertEquals(new BigDecimal("24.50"), p.getImporte());
      assertEquals("24.50 USD", p.getImporteFormateado());
      assertEquals("USD", p.getMoneda());
      assertEquals("PAGADO", p.getEstado());
      assertTrue(p.isPagado());
      assertFalse(p.isAnulado());
      assertEquals("000021", p.getNumeroMovimiento());
      assertEquals("1,225.50 USD", p.getNuevoSaldoFormateado());
      assertEquals("", p.getFechaAnulacion());
    }

    @Test
    void pagarQrWithARepeatedKeyReturnsTheOriginalPayment() {
      ResultadoPago r = service.pagarQr(CLIENTE, FakePagoQrWebService.QR, new BigDecimal("24.50"),
          FakePagoQrWebService.CLAVE_REPETIDA);

      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("El pago ya fue registrado anteriormente", r.mensaje());
      assertEquals(FakePagoQrWebService.REF_PAGADO, r.getPago().getReferencia());
    }

    @Test
    void pagarQrWithInsufficientBalanceReturnsServerError() {
      ResultadoPago r = service.pagarQr(CLIENTE, FakePagoQrWebService.QR, new BigDecimal("5000"), CLAVE);

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("Saldo insuficiente", r.mensaje());
      assertNull(r.getPago());
    }

    @Test
    void consultarPagoOfAReversedPaymentMapsTheAudit() {
      ResultadoPago r = service.consultarPago(EMPLEADO, FakePagoQrWebService.REF_ANULADO);

      assertEquals("consultarPago|" + EMPLEADO + "|" + FakePagoQrWebService.REF_ANULADO, fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      Pago p = r.getPago();
      assertEquals("ANULADO", p.getEstado());
      assertTrue(p.isAnulado());
      assertFalse(p.isPagado());
      assertEquals("cajero", p.getAnuladoPor());
      assertEquals("Cobro duplicado", p.getMotivoAnulacion());
      assertEquals("02/12/2026 16:45", p.getFechaAnulacion());
      assertEquals("", p.getNuevoSaldoFormateado());
    }

    @Test
    void consultarPagoOfAnUnknownReferenceReturnsServerError() {
      ResultadoPago r = service.consultarPago(CLIENTE, "PQR-X");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("El pago no existe", r.mensaje());
      assertNull(r.getPago());
    }

    @Test
    void historialPagosSendsTheAccountAndListsNewestFirst() {
      HistorialPagos h = service.historialPagos(EMPLEADO, "00100001");

      assertEquals("historialPagos|" + EMPLEADO + "|00100001", fake.lastCall);
      assertEquals(EstadosEnum.OK, h.estado());
      List<Pago> pagos = h.getPagos();
      assertEquals(2, pagos.size());
      assertEquals(FakePagoQrWebService.REF_PAGADO, pagos.get(0).getReferencia());
      assertEquals(FakePagoQrWebService.REF_ANULADO, pagos.get(1).getReferencia());
      assertFalse(h.isSinPagos());
    }

    @Test
    void historialPagosWithoutPaymentsIsEmpty() {
      HistorialPagos h = service.historialPagos(EMPLEADO, "00100004");

      assertEquals(EstadosEnum.OK, h.estado());
      assertTrue(h.isSinPagos());
    }

    @Test
    void historialPagosWithInvalidTokenReturnsServerError() {
      HistorialPagos h = service.historialPagos("token-falso", "");

      assertEquals(EstadosEnum.ERROR, h.estado());
      assertEquals(FakePagoQrWebService.TOKEN_INVALIDO, h.mensaje());
      assertTrue(h.isSinPagos());
    }

    @Test
    void anularPagoSendsTheReasonAndMapsTheReversedPayment() {
      ResultadoPago r = service.anularPago(EMPLEADO, FakePagoQrWebService.REF_PAGADO, "Error de cobro");

      assertEquals("anularPago|" + EMPLEADO + "|" + FakePagoQrWebService.REF_PAGADO + "|Error de cobro",
          fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("Pago anulado correctamente", r.mensaje());
      assertTrue(r.getPago().isAnulado());
      assertEquals("Error de cobro", r.getPago().getMotivoAnulacion());
    }

    @Test
    void anularPagoTwiceReturnsServerError() {
      ResultadoPago r = service.anularPago(EMPLEADO, FakePagoQrWebService.REF_ANULADO, "Otra vez");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("El pago ya fue anulado", r.mensaje());
      assertNull(r.getPago());
    }
  }

  /** Nothing is listening: every operation answers estado ERROR with the connection message. */
  @Test
  void serverDownReturnsConnectionErrorForEveryOperation() {
    String expected = "No se pudo conectar con el servidor: " + WsConfig.getEndpoint("PagoQrWebService");

    RegistroEstablecimiento registro =
        service.registrarEstablecimiento(EMPLEADO, "n", "1790099999001", "d", "", "", "001");
    assertEquals(EstadosEnum.ERROR, registro.estado());
    assertEquals(expected, registro.mensaje());
    assertNull(registro.getEstablecimiento());

    ListaEstablecimientos lista = service.listarEstablecimientos(EMPLEADO);
    assertEquals(EstadosEnum.ERROR, lista.estado());
    assertEquals(expected, lista.mensaje());
    assertTrue(lista.isSinEstablecimientos());

    ConsultaQr qr = service.consultarQr(CLIENTE, FakePagoQrWebService.QR);
    assertEquals(EstadosEnum.ERROR, qr.estado());
    assertEquals(expected, qr.mensaje());
    assertNull(qr.getComercio());

    for (ResultadoPago r : new ResultadoPago[] {
        service.pagarQr(CLIENTE, FakePagoQrWebService.QR, BigDecimal.ONE, CLAVE),
        service.consultarPago(CLIENTE, "PQR-1"),
        service.anularPago(EMPLEADO, "PQR-1", "m")}) {
      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals(expected, r.mensaje());
      assertNull(r.getPago());
    }

    HistorialPagos h = service.historialPagos(CLIENTE, "");
    assertEquals(EstadosEnum.ERROR, h.estado());
    assertEquals(expected, h.mensaje());
    assertTrue(h.isSinPagos());
  }
}
