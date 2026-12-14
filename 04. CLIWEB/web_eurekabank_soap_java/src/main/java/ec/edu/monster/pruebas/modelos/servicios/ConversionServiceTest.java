package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.fakes.FakeConversionWebService;
import ec.edu.monster.fakes.FakeLoginWebService;
import ec.edu.monster.fakes.FakeSoapServer;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import ec.edu.monster.ws.conversion.EstadosEnum;
import jakarta.xml.ws.Endpoint;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * ConversionService against a fake SOAP server (never the real Frankfurter): the rate and the
 * equivalent come from the server; the client only sends the amount and maps the answer.
 */
class ConversionServiceTest {
  private static final String EMPLEADO = FakeLoginWebService.TOKEN;
  private static final String CLIENTE = FakeLoginWebService.TOKEN_CLIENTE;
  private final ConversionService service = new ConversionService();

  @Nested
  class WithServer {
    private final FakeConversionWebService fake = new FakeConversionWebService();
    private Endpoint server;

    @BeforeEach
    void start() {
      server = FakeSoapServer.publish("ConversionWebService", fake);
    }

    @AfterEach
    void stop() {
      server.stop();
    }

    @Test
    void listarMonedasMapsCodesAndNames() {
      ListaMonedas l = service.listarMonedas();

      assertEquals("listarMonedas", fake.lastCall);
      assertTrue(l.isOk());
      assertEquals(List.of("EUR (Euro)", "GBP (Libra esterlina)", "JPY (Yen japonés)"),
          l.getMonedas().stream().map(ListaMonedas.Moneda::getEtiqueta).toList());
      assertTrue(l.contiene("JPY"));
      assertFalse(l.contiene("XYZ"));
    }

    @Test
    void convertirMontoSendsTheChosenAmountAndMapsTheServerAnswer() {
      ResultadoConversion r = service.convertirMonto(CLIENTE, "00100001", new BigDecimal("20.00"), "EUR");

      assertEquals("convertirMonto|" + CLIENTE + "|00100001|20.00|EUR", fake.lastCall);
      assertTrue(r.isOk());
      assertEquals("Conversión realizada correctamente", r.getMensaje());
      Conversion c = r.getConversion();
      assertEquals("18.48", c.getImporteConvertidoFormateado());
      assertEquals("0.92404", c.getTasaFormateada());
      assertEquals("12/12/2026", c.getFechaTasaFormateada());
      assertEquals("480.00 USD", c.getSaldoRestanteFormateado());
      assertEquals("Frankfurter", c.getProveedor());
      assertEquals("20.00 USD = 18.48 EUR (tasa 0.92404 al 12/12/2026). Valor referencial.", c.getResumen());
    }

    @Test
    void employeeCanConvertWithAnotherCurrency() {
      ResultadoConversion r = service.convertirMonto(EMPLEADO, "00100001", new BigDecimal("10.83"), "JPY");

      assertTrue(r.isOk());
      // revisado y aprobado por Marcos Escobar: JPY has no decimals
      assertEquals("1,693", r.getConversion().getImporteConvertidoFormateado());
    }

    @Test
    void serverMessagesAreReturnedAsIs() {
      assertError(FakeConversionWebService.SUPERA_SALDO,
          service.convertirMonto(CLIENTE, "00100001", new BigDecimal("500.01"), "EUR"));
      assertError(FakeConversionWebService.SIN_TASA,
          service.convertirMonto(CLIENTE, "00100001", new BigDecimal("20"), "GBP"));
      assertError("Moneda no admitida",
          service.convertirMonto(CLIENTE, "00100001", new BigDecimal("20"), "XYZ"));
      assertError(FakeConversionWebService.NO_PERMITIDO,
          service.convertirMonto(CLIENTE, "00100002", new BigDecimal("20"), "EUR"));
      assertError(FakeConversionWebService.TOKEN_INVALIDO,
          service.convertirMonto("token-falso", "00100001", new BigDecimal("20"), "EUR"));
    }

    private void assertError(String mensaje, ResultadoConversion r) {
      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals(mensaje, r.getMensaje());
      assertNull(r.getConversion());
    }
  }

  /** Nothing is listening: both operations answer estado ERROR with the ECUD connection message. */
  @Test
  void serverDownReturnsTheEcudConnectionMessage() {
    ListaMonedas l = service.listarMonedas();
    assertEquals(EstadosEnum.ERROR, l.estado());
    assertEquals(ConversionService.SIN_CONEXION, l.getMensaje());
    assertTrue(l.getMonedas().isEmpty());

    ResultadoConversion r = service.convertirMonto(CLIENTE, "00100001", BigDecimal.TEN, "EUR");
    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals(ConversionService.SIN_CONEXION, r.getMensaje());
  }
}
