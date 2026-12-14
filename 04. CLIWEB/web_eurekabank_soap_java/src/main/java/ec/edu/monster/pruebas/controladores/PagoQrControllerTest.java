package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Tests the "Pagar con QR" controller (Cliente) with Mockito mocks; PagoQrService is a mock and
 * the session keeps its attributes in a map, so a request opened by one GET is seen by the next.
 * GET /pago-qr                          -> scanner + manual entry with a new open payment request
 * GET /pago-qr?contenido=QR&solicitud=S -> merchant data + amount form with the key bound to S
 * POST /pago-qr                         -> validates S, its key and the amount, pays, closes S and
 *                                          redirects to the receipt (PRG)
 */
class PagoQrControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/pago-qr.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";
  private static final String CLAVE = "9b1d2c3e-4f50-4a61-8b72-c3d4e5f60718";
  private static final String UUID_REGEX =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final String EXPIRADA =
      "La solicitud de pago no es válida o expiró, escanee el código nuevamente";
  private static final ConsultaQr.Comercio COMERCIO = new ConsultaQr.Comercio(
      "Supermercado TuMonster", "1790012345001", "Av. 10 de Agosto N25-50, Quito", QR);

  private final PagoQrService service = mock(PagoQrService.class);
  private final PagoQrController controller = new PagoQrController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);
  private final HttpSession session = mock(HttpSession.class);
  private final Map<String, Object> atributos = new HashMap<>();

  @BeforeEach
  void setUp() {
    when(request.getRequestDispatcher(VISTA)).thenReturn(dispatcher);
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute(anyString())).thenAnswer(i -> atributos.get(i.getArgument(0, String.class)));
    doAnswer(i -> atributos.put(i.getArgument(0), i.getArgument(1)))
        .when(session).setAttribute(anyString(), any());
    atributos.put("token", "abc123");
    atributos.put("tipoUsuario", "Cliente");
    atributos.put("cuenta", "00100001");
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

  private void givenPost(String solicitud, String contenido, String importe, String clave) {
    givenPost(contenido, importe, clave);
    when(request.getParameter("solicitud")).thenReturn(solicitud);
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

  // Another browser request on the same session (the shared request mock stays untouched)
  private HttpServletRequest otraPeticion(Map<String, String> parametros) {
    HttpServletRequest otra = mock(HttpServletRequest.class);
    when(otra.getRequestDispatcher(VISTA)).thenReturn(mock(RequestDispatcher.class));
    when(otra.getContextPath()).thenReturn(CTX);
    when(otra.getSession(false)).thenReturn(session);
    parametros.forEach((nombre, valor) -> when(otra.getParameter(nombre)).thenReturn(valor));
    return otra;
  }

  private static Object atributo(HttpServletRequest peticion, String nombre) {
    ArgumentCaptor<Object> valor = ArgumentCaptor.forClass(Object.class);
    verify(peticion).setAttribute(eq(nombre), valor.capture());
    return valor.getValue();
  }

  // GET /pago-qr: the scanner, returns the request id it issued
  private String escanear() throws Exception {
    HttpServletRequest otra = otraPeticion(Map.of());
    controller.doGet(otra, mock(HttpServletResponse.class));
    return (String) atributo(otra, "solicitud");
  }

  // GET /pago-qr?contenido=QR&solicitud=S: returns the key rendered in the confirmation
  private String confirmar(String solicitud) throws Exception {
    givenQrOk();
    HttpServletRequest otra = otraPeticion(Map.of("contenido", QR, "solicitud", solicitud));
    controller.doGet(otra, mock(HttpServletResponse.class));
    verify(otra).setAttribute("vista", "confirmacion");
    String clave = (String) atributo(otra, "claveIdempotencia");
    clearInvocations(service);
    return clave;
  }

  private void givenPagoOk(String clave, String referencia) {
    when(service.pagarQr("abc123", QR, new BigDecimal("24.50"), clave)).thenReturn(
        new ResultadoPago(EstadosEnum.OK, "Pago realizado correctamente", pago(referencia)));
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);
    controller.doPost(request, response);

    verify(response, times(2)).sendRedirect(CTX + "/login");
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
    verify(request, never()).setAttribute(eq("error"), any());
    verify(service, never()).consultarQr(anyString(), anyString());
    verify(dispatcher).forward(request, response);
  }

  // S23: each scan opens one payment request
  @Test
  void theScannerIssuesANewOpenRequest() throws Exception {
    controller.doGet(request, response);

    String solicitud = (String) atributo(request, "solicitud");
    assertTrue(solicitud.matches(UUID_REGEX), solicitud);
    // The request is open: its confirmation renders the form with a key
    assertTrue(confirmar(solicitud).matches(UUID_REGEX));
  }

  @Test
  void blankContentIsRejectedWithoutCallingTheServer() throws Exception {
    String solicitud = escanear();
    when(request.getParameter("solicitud")).thenReturn(solicitud);
    when(request.getParameter("contenido")).thenReturn("   ");

    controller.doGet(request, response);

    verify(request).setAttribute("errores", Map.of("contenido", "Ingrese el contenido del código QR"));
    verify(request).setAttribute("vista", "escaner");
    // The same request is kept for the next try
    verify(request).setAttribute("solicitud", solicitud);
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  @Test
  void badlyFormattedContentIsRejectedWithoutCallingTheServer() throws Exception {
    String solicitud = escanear();
    when(request.getParameter("solicitud")).thenReturn(solicitud);
    when(request.getParameter("contenido")).thenReturn("00100001");

    controller.doGet(request, response);

    verify(request).setAttribute("contenido", "00100001");
    verify(request).setAttribute("errores", Map.of("contenido", "El código QR no tiene un formato válido"));
    verify(request).setAttribute("vista", "escaner");
    verify(request).setAttribute("solicitud", solicitud);
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  // S14: the merchant name is shown before confirming
  @Test
  void validContentShowsTheMerchantAndAServerGeneratedKey() throws Exception {
    String solicitud = escanear();
    when(request.getParameter("solicitud")).thenReturn(solicitud);
    when(request.getParameter("contenido")).thenReturn(" " + QR + " ");
    givenQrOk();

    controller.doGet(request, response);

    verify(service).consultarQr("abc123", QR);
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("contenido", QR);
    verify(request).setAttribute("solicitud", solicitud);
    String clave = (String) atributo(request, "claveIdempotencia");
    assertTrue(clave.matches(UUID_REGEX), clave);
    verify(request).setAttribute("vista", "confirmacion");
    verify(dispatcher).forward(request, response);
  }

  // S23 (replaces "eachConfirmationGetsADifferentKey"): a fresh key on every GET let Back pay twice
  @Test
  void theSameRequestReusesItsKeyAcrossGets() throws Exception {
    String solicitud = escanear();

    String primera = confirmar(solicitud);
    String segunda = confirmar(solicitud);

    assertEquals(primera, segunda);
  }

  @Test
  void eachScanGetsADifferentKey() throws Exception {
    assertNotEquals(confirmar(escanear()), confirmar(escanear()));
  }

  // S23: Back after paying re-GETs the confirmation of a closed request
  @Test
  void backAfterPayingShowsTheClosedRequestWithItsReceipt() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPagoOk(clave, "PQR-20261208-00000021");
    controller.doPost(otraPeticion(Map.of("solicitud", solicitud, "contenido", QR,
        "importe", "24.50", "claveIdempotencia", clave)), mock(HttpServletResponse.class));
    clearInvocations(service);
    when(request.getParameter("solicitud")).thenReturn(solicitud);
    when(request.getParameter("contenido")).thenReturn(QR);

    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("vista", "pagado");
    verify(request).setAttribute("referencia", "PQR-20261208-00000021");
    verify(request, never()).setAttribute(eq("claveIdempotencia"), any());
    verify(request, never()).setAttribute(eq("comercio"), any());
    verify(service, never()).consultarQr(anyString(), anyString());
    verify(dispatcher).forward(request, response);
    assertNotPaid();
  }

  @Test
  void anUnknownRequestGoesBackToTheScannerWithANewOne() throws Exception {
    when(request.getParameter("solicitud")).thenReturn(CLAVE);
    when(request.getParameter("contenido")).thenReturn(QR);

    controller.doGet(request, response);

    verify(request).setAttribute("error", EXPIRADA);
    verify(request).setAttribute("vista", "escaner");
    String nueva = (String) atributo(request, "solicitud");
    assertNotEquals(CLAVE, nueva);
    assertTrue(confirmar(nueva).matches(UUID_REGEX));
    verify(request, never()).setAttribute(eq("claveIdempotencia"), any());
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  @Test
  void aMissingRequestGoesBackToTheScanner() throws Exception {
    when(request.getParameter("contenido")).thenReturn(QR);

    controller.doGet(request, response);

    verify(request).setAttribute("error", EXPIRADA);
    verify(request).setAttribute("vista", "escaner");
    assertNotNull(atributo(request, "solicitud"));
    verify(service, never()).consultarQr(anyString(), anyString());
  }

  // QR02 / QR03 / QR04: the server rejects the code, its message is shown as is
  @Test
  void rejectedCodeShowsTheServerMessage() throws Exception {
    String solicitud = escanear();
    when(request.getParameter("solicitud")).thenReturn(solicitud);
    when(request.getParameter("contenido")).thenReturn(QR);
    when(service.consultarQr("abc123", QR))
        .thenReturn(ConsultaQr.error(EstadosEnum.ERROR, "El código QR ha expirado"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "El código QR ha expirado");
    verify(request).setAttribute("vista", "escaner");
    verify(request).setAttribute("solicitud", solicitud);
    verify(request, never()).setAttribute(eq("comercio"), any());
    verify(request, never()).setAttribute(eq("claveIdempotencia"), any());
  }

  @Test
  void postPaysWithTheKeyAndRedirectsToTheReceipt() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "24,50", clave);
    givenPagoOk(clave, "PQR-20261208-00000021");

    controller.doPost(request, response);

    verify(service).pagarQr("abc123", QR, new BigDecimal("24.50"), clave);
    verify(session).setAttribute("comprobantePago", Map.of(
        "referencia", "PQR-20261208-00000021",
        "mensaje", "Pago realizado correctamente",
        "nuevoSaldo", "1,225.50 USD"));
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000021");
    verify(dispatcher, never()).forward(request, response);
  }

  @Test
  void postRepeatedKeyStillGoesToTheOriginalReceipt() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "24.50", clave);
    when(service.pagarQr("abc123", QR, new BigDecimal("24.50"), clave)).thenReturn(new ResultadoPago(
        EstadosEnum.OK, "El pago ya fue registrado anteriormente", pago("PQR-20261208-00000021")));

    controller.doPost(request, response);

    ArgumentCaptor<Object> flash = ArgumentCaptor.forClass(Object.class);
    verify(session).setAttribute(eq("comprobantePago"), flash.capture());
    assertEquals("El pago ya fue registrado anteriormente", ((Map<?, ?>) flash.getValue()).get("mensaje"));
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000021");
  }

  @Test
  void referenceIsUrlEncodedInTheRedirect() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "1", clave);
    when(service.pagarQr("abc123", QR, new BigDecimal("1"), clave)).thenReturn(
        new ResultadoPago(EstadosEnum.OK, "Pago realizado correctamente", pago("PQR 1&x=2")));

    controller.doPost(request, response);

    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR+1%26x%3D2");
  }

  // QR06: negative amount rejected before calling the server; the same key is kept
  @Test
  void postInvalidAmountShowsTheConfirmationAgainWithTheSameKey() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "-5", clave);

    controller.doPost(request, response);

    verify(request).setAttribute("errores",
        Map.of("importe", "El importe debe ser mayor que cero y tener como máximo dos decimales"));
    verify(request).setAttribute("importe", "-5");
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("claveIdempotencia", clave);
    verify(request).setAttribute("solicitud", solicitud);
    verify(request).setAttribute("vista", "confirmacion");
    verify(dispatcher).forward(request, response);
    assertNotPaid();
  }

  @Test
  void postWithMoreThanTwoDecimalsIsRejected() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "1.234", clave);

    controller.doPost(request, response);

    verify(request).setAttribute("errores",
        Map.of("importe", "El importe debe ser mayor que cero y tener como máximo dos decimales"));
    assertNotPaid();
  }

  @Test
  void postWithATamperedKeyOrContentIsRejected() throws Exception {
    String solicitud = escanear();
    confirmar(solicitud);
    givenPost(solicitud, QR, "10", "no-es-una-clave");

    controller.doPost(request, response);

    verify(request).setAttribute("error", "La solicitud de pago no es válida, escanee el código nuevamente");
    verify(request).setAttribute("vista", "escaner");
    verify(service, never()).consultarQr(anyString(), anyString());
    assertNotPaid();

    givenPost("EUREKABANK|PAY|x", "10", CLAVE);
    controller.doPost(request, response);
    verify(request, times(2)).setAttribute("vista", "escaner");
    assertNotPaid();
  }

  // S23: only the key the server bound to the request is accepted
  @Test
  void postWithAKeyNotBoundToTheRequestIsRejected() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    String otraClave = confirmar(escanear());
    givenPost(solicitud, QR, "24.50", otraClave);

    controller.doPost(request, response);

    verify(request).setAttribute("error", EXPIRADA);
    verify(request).setAttribute("vista", "escaner");
    assertNotEquals(solicitud, atributo(request, "solicitud"));
    verify(request, never()).setAttribute(eq("claveIdempotencia"), any());
    verify(service, never()).consultarQr(anyString(), anyString());
    assertNotPaid();
    // The request is still open with its own key
    assertEquals(clave, confirmar(solicitud));
  }

  @Test
  void postWithAWellFormedKeyButNoRequestIsRejected() throws Exception {
    givenPost(QR, "24.50", CLAVE);

    controller.doPost(request, response);

    verify(request).setAttribute("error", EXPIRADA);
    verify(request).setAttribute("vista", "escaner");
    assertNotPaid();
  }

  // S23: once paid, the same request can never pay again
  @Test
  void postOnAClosedRequestIsRejected() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPagoOk(clave, "PQR-20261208-00000021");
    controller.doPost(otraPeticion(Map.of("solicitud", solicitud, "contenido", QR,
        "importe", "24.50", "claveIdempotencia", clave)), mock(HttpServletResponse.class));
    clearInvocations(service);
    givenPost(solicitud, QR, "24.50", clave);

    controller.doPost(request, response);

    verify(request).setAttribute("error", EXPIRADA);
    verify(request).setAttribute("vista", "escaner");
    verify(service, never()).consultarQr(anyString(), anyString());
    assertNotPaid();
  }

  // QR10: insufficient balance, shown as is on the confirmation with the same key
  @Test
  void postServerErrorIsShownOnTheConfirmation() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "5000", clave);
    givenQrOk();
    when(service.pagarQr("abc123", QR, new BigDecimal("5000"), clave))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "Saldo insuficiente"));

    controller.doPost(request, response);

    verify(request).setAttribute("error", "Saldo insuficiente");
    verify(request).setAttribute("comercio", COMERCIO);
    verify(request).setAttribute("claveIdempotencia", clave);
    verify(request).setAttribute("solicitud", solicitud);
    verify(request).setAttribute("importe", "5000");
    verify(request).setAttribute("vista", "confirmacion");
    verify(session, never()).setAttribute(eq("comprobantePago"), any());
    verify(response, never()).sendRedirect(anyString());
  }

  // S23: a failed payment leaves the request open with the same key, so a retry stays idempotent
  @Test
  void aServerErrorKeepsTheRequestOpenWithTheSameKey() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    when(service.pagarQr("abc123", QR, new BigDecimal("24.50"), clave))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "No se pudo conectar con el servidor"))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Pago realizado correctamente",
            pago("PQR-20261208-00000021")));
    controller.doPost(otraPeticion(Map.of("solicitud", solicitud, "contenido", QR,
        "importe", "24.50", "claveIdempotencia", clave)), mock(HttpServletResponse.class));

    assertEquals(clave, confirmar(solicitud));
    givenPost(solicitud, QR, "24.50", clave);
    controller.doPost(request, response);

    verify(service).pagarQr("abc123", QR, new BigDecimal("24.50"), clave);
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000021");
  }

  // S23: paying the same merchant again needs a new scan, which opens a new request
  @Test
  void aNewScanAfterPayingIssuesANewOpenRequest() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPagoOk(clave, "PQR-20261208-00000021");
    controller.doPost(otraPeticion(Map.of("solicitud", solicitud, "contenido", QR,
        "importe", "24.50", "claveIdempotencia", clave)), mock(HttpServletResponse.class));

    String nueva = escanear();

    assertNotEquals(solicitud, nueva);
    String nuevaClave = confirmar(nueva);
    assertNotEquals(clave, nuevaClave);
    givenPost(nueva, QR, "24.50", nuevaClave);
    givenPagoOk(nuevaClave, "PQR-20261208-00000022");
    controller.doPost(request, response);
    verify(response).sendRedirect(CTX + "/comprobante?referencia=PQR-20261208-00000022");
  }

  @Test
  void postServerErrorWhenTheCodeIsNoLongerValidGoesBackToTheScanner() throws Exception {
    String solicitud = escanear();
    String clave = confirmar(solicitud);
    givenPost(solicitud, QR, "10", clave);
    when(service.consultarQr("abc123", QR))
        .thenReturn(ConsultaQr.error(EstadosEnum.ERROR, "El código QR no se encuentra activo"));
    when(service.pagarQr("abc123", QR, new BigDecimal("10"), clave))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "El código QR no se encuentra activo"));

    controller.doPost(request, response);

    verify(request).setAttribute("error", "El código QR no se encuentra activo");
    verify(request).setAttribute("vista", "escaner");
    verify(request).setAttribute("solicitud", solicitud);
    verify(request, never()).setAttribute(eq("comercio"), any());
  }

  // ---------- revisado y aprobado por Marcos Escobar: only USD accounts pay with QR ----------

  @Test
  void accountInAnotherCurrencyOnlySeesTheMessage() throws Exception {
    atributos.put("moneda", "EUR");

    controller.doGet(request, response);
    controller.doPost(request, response);

    verify(request, times(2)).setAttribute("error", "El pago con QR solo está disponible para cuentas en USD");
    verify(request, times(2)).setAttribute("vista", "noDisponible");
    verifyNoInteractions(service);
  }

  @Test
  void usdAccountOpensTheScanner() throws Exception {
    atributos.put("moneda", "USD");

    controller.doGet(request, response);

    verify(request).setAttribute("vista", "escaner");
  }
}
