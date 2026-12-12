package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.modelos.servicios.PagoQrService;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * POST /anular-pago (Empleado): reverses a payment and redirects back to the history with the
 * result as a one-time flash message (PRG). The reason is required.
 */
class AnularPagoControllerTest {
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String REF = "PQR-20261208-00000021";

  private final PagoQrService service = mock(PagoQrService.class);
  private final AnularPagoController controller = new AnularPagoController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final HttpSession session = mock(HttpSession.class);

  @BeforeEach
  void setUp() {
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");
    when(session.getAttribute("tipoUsuario")).thenReturn("Empleado");
  }

  private void givenForm(String referencia, String motivo, String cuenta) {
    when(request.getParameter("referencia")).thenReturn(referencia);
    when(request.getParameter("motivo")).thenReturn(motivo);
    when(request.getParameter("cuenta")).thenReturn(cuenta);
  }

  private static Pago anulado() {
    return new Pago(REF, "08/12/2026 10:30", "Supermercado TuMonster", "1790012345001", "00100001",
        new BigDecimal("24.50"), "USD", "ANULADO", "000021", new BigDecimal("1250.00"), "cajero",
        "Error de cobro", "08/12/2026 11:00");
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doPost(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(service, never()).anularPago(anyString(), anyString(), anyString());
  }

  @Test
  void getGoesBackToTheHistory() throws Exception {
    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/historial-pagos");
    verify(service, never()).anularPago(anyString(), anyString(), anyString());
  }

  @Test
  void reversesWithTheTrimmedReasonAndRedirectsToTheSameAccount() throws Exception {
    givenForm(REF, "  Error de cobro ", " 00100001 ");
    when(service.anularPago("abc123", REF, "Error de cobro"))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Pago anulado correctamente", anulado()));

    controller.doPost(request, response);

    verify(service).anularPago("abc123", REF, "Error de cobro");
    verify(session).setAttribute("resultadoAnulacion", Map.of(
        "tipo", "exito", "mensaje", "Pago anulado correctamente", "referencia", REF));
    verify(response).sendRedirect(CTX + "/historial-pagos?cuenta=00100001");
  }

  @Test
  void blankAccountGoesBackToTheRecentPayments() throws Exception {
    givenForm(REF, "Error de cobro", "");
    when(service.anularPago("abc123", REF, "Error de cobro"))
        .thenReturn(new ResultadoPago(EstadosEnum.OK, "Pago anulado correctamente", anulado()));

    controller.doPost(request, response);

    verify(response).sendRedirect(CTX + "/historial-pagos");
  }

  @Test
  void blankReasonIsRejectedWithoutCallingTheServer() throws Exception {
    givenForm(REF, "   ", null);

    controller.doPost(request, response);

    verify(session).setAttribute("resultadoAnulacion", Map.of(
        "tipo", "error", "mensaje", "Ingrese el motivo de la anulación", "referencia", REF));
    verify(response).sendRedirect(CTX + "/historial-pagos");
    verify(service, never()).anularPago(anyString(), anyString(), anyString());
  }

  @Test
  void reasonLongerThan200IsRejected() throws Exception {
    givenForm(REF, "m".repeat(201), null);

    controller.doPost(request, response);

    verify(session).setAttribute("resultadoAnulacion", Map.of(
        "tipo", "error", "mensaje", "El motivo debe tener como máximo 200 caracteres", "referencia", REF));
    verify(service, never()).anularPago(anyString(), anyString(), anyString());
  }

  @Test
  void blankReferenceIsRejected() throws Exception {
    givenForm(null, "Error", null);

    controller.doPost(request, response);

    verify(session).setAttribute("resultadoAnulacion", Map.of(
        "tipo", "error", "mensaje", "Indique la referencia del pago", "referencia", ""));
    verify(service, never()).anularPago(anyString(), anyString(), anyString());
  }

  // S15: a payment can be reversed only once; the server message is shown as is
  @Test
  void serverErrorIsShownAsIs() throws Exception {
    givenForm(REF, "Otra vez", "00100001");
    when(service.anularPago("abc123", REF, "Otra vez"))
        .thenReturn(ResultadoPago.error(EstadosEnum.ERROR, "El pago ya fue anulado"));

    controller.doPost(request, response);

    verify(session).setAttribute("resultadoAnulacion", Map.of(
        "tipo", "error", "mensaje", "El pago ya fue anulado", "referencia", REF));
    verify(response).sendRedirect(CTX + "/historial-pagos?cuenta=00100001");
  }
}
