package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.modelos.servicios.PagoQrService;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Tests the "Pagar con QR" controller (Cliente) with Mockito mocks; PagoQrService is a mock.
 * GET /pago-qr                -> scanner + manual entry
 * GET /pago-qr?contenido=QR   -> merchant data + amount form with a fresh idempotency key
 * POST /pago-qr               -> validates the amount, pays and redirects to the receipt (PRG)
 */
class PagoQrControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/pago-qr.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";
  private static final String CLAVE = "9b1d2c3e-4f50-4a61-8b72-c3d4e5f60718";
  private static final String UUID_REGEX =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final ConsultaQr.Comercio COMERCIO = new ConsultaQr.Comercio(
      "Supermercado TuMonster", "1790012345001", "Av. 10 de Agosto N25-50, Quito", QR);

  private final PagoQrService service = mock(PagoQrService.class);
  private final PagoQrController controller = new PagoQrController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);
  private final HttpSession session = mock(HttpSession.class);

  @BeforeEach
  void setUp() {
    when(request.getRequestDispatcher(VISTA)).thenReturn(dispatcher);
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");
    when(session.getAttribute("tipoUsuario")).thenReturn("Cliente");
    when(session.getAttribute("cuenta")).thenReturn("00100001");
  }

  private void givenQrOk() {
    when(service.consultarQr("abc123", QR))
        .thenReturn(new ConsultaQr(EstadosEnum.OK, "Código QR válido", COMERCIO));
  }

  private void givenPost(String contenido, String importe, String clave) {
    when(request.getParameter("contenido")).thenReturn(contenido);
    when(request.getParameter("importe")).thenReturn(importe);
    when(request.getParameter("claveIdempotencia")).thenReturn(clave);
  }

  private static Pago pago(String referencia) {
    return new Pago(referencia, "08/12/2026 10:30", "Supermercado TuMonster", "1790012345001",
        "00100001", new BigDecimal("24.50"), "USD", "PAGADO", "000021", new BigDecimal("1225.50"),
        null, null, "");
  }

  private void assertNotPaid() throws Exception {
    verify(service, never()).pagarQr(anyString(), anyString(), any(), anyString());
    verify(response, never()).sendRedirect(anyString());
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);
    controller.doPost(request, response);

    verify(response, org.mockito.Mockito.times(2)).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(service, never()).consultarQr(anyString(), anyString());
    verify(service, never()).pagarQr(anyString(), anyString(), any(), anyString());
  }

  @Test
  void firstVisitShowsTheScannerWithTheOwnAccount() throws Exception {
    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("cuenta", "00100001");
    verify(request).setAttribute("vista", "escaner");
    verify(request, never()).setAttribute(eq("errores"), any());
    verify(service, never()).consultarQr(anyString(), anyString());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void blankContentIsRejectedWithoutCallingTheServer() throws Exception {
    when(request.getParameter("contenido")).thenReturn("   ");

    controller.doGet(request, response);

    verify(request).setAttribute("errores", Map.of("contenido", "Ingrese el contenido del código QR"));
    verify(request).setAttribute("vista", "escaner");
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  @Test
  void badlyFormattedContentIsRejectedWithoutCallingTheServer() throws Exception {
    when(request.getParameter("contenido")).thenReturn("00100001");

    controller.doGet(request, response);

    verify(request).setAttribute("contenido", "00100001");
    verify(request).setAttribute("errores", Map.of("contenido", "El código QR no tiene un formato válido"));
    verify(request).setAttribute("vista", "escaner");
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  // S14: the merchant name is shown before confirming
  @Test
  void validContentShowsTheMerchantAndAFreshIdempotencyKey() throws Exception {
    when(request.getParameter("contenido")).thenReturn(" " + QR + " ");
    givenQrOk();

    controller.doGet(request, response);

    verify(service).consultarQr("abc123", QR);
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("contenido", QR);
    ArgumentCaptor<Object> clave = ArgumentCaptor.forClass(Object.class);
    verify(request).setAttribute(eq("claveIdempotencia"), clave.capture());
    assertTrue(clave.getValue().toString().matches(UUID_REGEX), clave.getValue().toString());
    verify(request).setAttribute("vista", "confirmacion");
    verify(dispatcher).forward(request, response);
  }

  @Test
  void eachConfirmationGetsADifferentKey() throws Exception {
    when(request.getParameter("contenido")).thenReturn(QR);
    givenQrOk();
    ArgumentCaptor<Object> clave = ArgumentCaptor.forClass(Object.class);

    controller.doGet(request, response);
    controller.doGet(request, response);

    verify(request, org.mockito.Mockito.times(2)).setAttribute(eq("claveIdempotencia"), clave.capture());
    assertTrue(!clave.getAllValues().get(0).equals(clave.getAllValues().get(1)));
  }

  // QR02 / QR03 / QR04: the server rejects the code, its message is shown as is
  @Test
  void rejectedCodeShowsTheServerMessage() throws Exception {
    when(request.getParameter("contenido")).thenReturn(QR);
    when(service.consultarQr("abc123", QR))
        .thenReturn(ConsultaQr.error(EstadosEnum.ERROR, "El código QR ha expirado"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "El código QR ha expirado");
    verify(request).setAttribute("vista", "escaner");
    verify(request, never()).setAttribute(eq("comercio"), any());
    verify(request, never()).setAttribute(eq("claveIdempotencia"), any());
  }

  @Test
  void postPaysWithTheKeyAndRedirectsToTheReceipt() throws Exception {
    givenPost(QR, "24,50", CLAVE);
    when(service.pagarQr("abc123", QR, new BigDecimal("24.50"), CLAVE)).thenReturn(
        new ResultadoPago(EstadosEnum.OK, "Pago realizado correctamente", pago("PQR-20261208-00000021")));

    controller.doPost(request, response);

    verify(service).pagarQr("abc123", QR, new BigDecimal("24.50"), CLAVE);
    verify(session).setAttribute("comprobantePago", Map.of(
        "referencia", "PQR-20261208-00000021",
        "mensaje", "Pago realizado correctamente",
        "nuevoSaldo", "$ 1,225.50"));
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000021");
    verify(dispatcher, never()).forward(request, response);
  }

  @Test
  void postRepeatedKeyStillGoesToTheOriginalReceipt() throws Exception {
    givenPost(QR, "24.50", CLAVE);
    when(service.pagarQr("abc123", QR, new BigDecimal("24.50"), CLAVE)).thenReturn(new ResultadoPago(
        EstadosEnum.OK, "El pago ya fue registrado anteriormente", pago("PQR-20261208-00000021")));

    controller.doPost(request, response);

    ArgumentCaptor<Object> flash = ArgumentCaptor.forClass(Object.class);
    verify(session).setAttribute(eq("comprobantePago"), flash.capture());
    assertEquals("El pago ya fue registrado anteriormente", ((Map<?, ?>) flash.getValue()).get("mensaje"));
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000021");
  }

  @Test
  void referenceIsUrlEncodedInTheRedirect() throws Exception {
    givenPost(QR, "1", CLAVE);
    when(service.pagarQr("abc123", QR, new BigDecimal("1"), CLAVE)).thenReturn(
        new ResultadoPago(EstadosEnum.OK, "Pago realizado correctamente", pago("PQR 1&x=2")));

    controller.doPost(request, response);

    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR+1%26x%3D2");
  }

  // QR06: negative amount rejected before calling the server; the same key is kept
  @Test
  void postInvalidAmountShowsTheConfirmationAgainWithTheSameKey() throws Exception {
    givenPost(QR, "-5", CLAVE);
    givenQrOk();

    controller.doPost(request, response);

    verify(request).setAttribute("errores",
        Map.of("importe", "El importe debe ser mayor que cero y tener como máximo dos decimales"));
    verify(request).setAttribute("importe", "-5");
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("claveIdempotencia", CLAVE);
    verify(request).setAttribute("vista", "confirmacion");
    verify(dispatcher).forward(request, response);
    assertNotPaid();
  }

  @Test
  void postWithMoreThanTwoDecimalsIsRejected() throws Exception {
    givenPost(QR, "1.234", CLAVE);
    givenQrOk();

    controller.doPost(request, response);

    verify(request).setAttribute("errores",
        Map.of("importe", "El importe debe ser mayor que cero y tener como máximo dos decimales"));
    assertNotPaid();
  }

  @Test
  void postWithATamperedKeyOrContentIsRejected() throws Exception {
    givenPost(QR, "10", "no-es-una-clave");

    controller.doPost(request, response);

    verify(request).setAttribute("error", "La solicitud de pago no es válida, escanee el código nuevamente");
    verify(request).setAttribute("vista", "escaner");
    verify(service, never()).consultarQr(anyString(), anyString());
    assertNotPaid();

    givenPost("EUREKABANK|PAY|x", "10", CLAVE);
    controller.doPost(request, response);
    verify(request, org.mockito.Mockito.times(2)).setAttribute("vista", "escaner");
    assertNotPaid();
  }

  // QR10: insufficient balance, shown as is on the confirmation with the same key
  @Test
  void postServerErrorIsShownOnTheConfirmation() throws Exception {
    givenPost(QR, "5000", CLAVE);
    givenQrOk();
    when(service.pagarQr("abc123", QR, new BigDecimal("5000"), CLAVE))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "Saldo insuficiente"));

    controller.doPost(request, response);

    verify(request).setAttribute("error", "Saldo insuficiente");
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("claveIdempotencia", CLAVE);
    verify(request).setAttribute("importe", "5000");
    verify(request).setAttribute("vista", "confirmacion");
    verify(session, never()).setAttribute(eq("comprobantePago"), any());
    verify(response, never()).sendRedirect(anyString());
  }

  @Test
  void postServerErrorWhenTheCodeIsNoLongerValidGoesBackToTheScanner() throws Exception {
    givenPost(QR, "10", CLAVE);
    when(service.consultarQr("abc123", QR))
        .thenReturn(ConsultaQr.error(EstadosEnum.ERROR, "El código QR no se encuentra activo"));
    when(service.pagarQr("abc123", QR, new BigDecimal("10"), CLAVE))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "El código QR no se encuentra activo"));

    controller.doPost(request, response);

    verify(request).setAttribute("error", "El código QR no se encuentra activo");
    verify(request).setAttribute("vista", "escaner");
    verify(request, never()).setAttribute(eq("comercio"), any());
  }
}
