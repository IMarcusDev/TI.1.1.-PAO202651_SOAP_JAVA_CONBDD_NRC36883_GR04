package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

/**
 * Tests the QR payment receipt (both roles; the server enforces ownership) with Mockito mocks.
 * Right after paying, the flash message and new balance of that payment are shown once.
 */
class ComprobanteControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/comprobante.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String REF = "PQR-20261208-00000021";

  private final PagoQrService service = mock(PagoQrService.class);
  private final ComprobanteController controller = new ComprobanteController(service);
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
  }

  private static Pago pago() {
    return new Pago(REF, "08/12/2026 10:30", "Supermercado TuMonster", "1790012345001", "00100001",
        new BigDecimal("24.50"), "USD", "PAGADO", "000021", null, null, null, "");
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(service, never()).consultarPago(anyString(), anyString());
  }

  @Test
  void blankReferenceIsRejectedWithoutCallingTheServer() throws Exception {
    when(request.getParameter("referencia")).thenReturn(" ");

    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("error", "Indique la referencia del pago");
    verify(service, never()).consultarPago(anyString(), anyString());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void showsThePaymentOfTheReference() throws Exception {
    Pago pago = pago();
    when(request.getParameter("referencia")).thenReturn(" " + REF + " ");
    when(service.consultarPago("abc123", REF))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Consulta de pago exitosa", pago));

    controller.doGet(request, response);

    verify(request).setAttribute("pago", pago);
    verify(request, never()).setAttribute(eq("error"), any());
    verify(request, never()).setAttribute(eq("exito"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void serverErrorIsShownAsIs() throws Exception {
    when(request.getParameter("referencia")).thenReturn("PQR-X");
    when(service.consultarPago("abc123", "PQR-X"))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "El pago no existe"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "El pago no existe");
    verify(request, never()).setAttribute(eq("pago"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void flashOfThisPaymentIsShownOnce() throws Exception {
    when(request.getParameter("referencia")).thenReturn(REF);
    when(session.getAttribute("comprobantePago")).thenReturn(Map.of(
        "referencia", REF, "mensaje", "Pago realizado correctamente", "nuevoSaldo", "1,225.50 USD"));
    when(service.consultarPago("abc123", REF))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Consulta de pago exitosa", pago()));

    controller.doGet(request, response);

    verify(session).removeAttribute("comprobantePago");
    verify(request).setAttribute("exito", "Pago realizado correctamente");
    verify(request).setAttribute("nuevoSaldo", "1,225.50 USD");
  }

  @Test
  void flashOfAnotherPaymentIsIgnored() throws Exception {
    when(request.getParameter("referencia")).thenReturn(REF);
    when(session.getAttribute("comprobantePago")).thenReturn(Map.of(
        "referencia", "PQR-OTRA", "mensaje", "Pago realizado correctamente", "nuevoSaldo", "1.00 USD"));
    when(service.consultarPago("abc123", REF))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Consulta de pago exitosa", pago()));

    controller.doGet(request, response);

    verify(request, never()).setAttribute(eq("exito"), any());
    verify(request, never()).setAttribute(eq("nuevoSaldo"), any());
  }
}
