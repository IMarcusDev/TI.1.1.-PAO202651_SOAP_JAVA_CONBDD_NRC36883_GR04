package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.servicios.PagoQrService;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the "Historial de pagos" controller with Mockito mocks.
 * Cliente: always the own account. Empleado: the typed account, blank = recent payments.
 */
class HistorialPagosControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/historial-pagos.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";

  private final PagoQrService service = mock(PagoQrService.class);
  private final HistorialPagosController controller = new HistorialPagosController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final RequestDispatcher dispatcher = mock(RequestDispatcher.class);
  private final HttpSession session = mock(HttpSession.class);
  private final HistorialPagos vacio = new HistorialPagos(EstadosEnum.OK, "Consulta de pagos exitosa", List.of());

  @BeforeEach
  void setUp() {
    when(request.getRequestDispatcher(VISTA)).thenReturn(dispatcher);
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");
    when(session.getAttribute("tipoUsuario")).thenReturn("Empleado");
  }

  private void givenCliente() {
    when(session.getAttribute("tipoUsuario")).thenReturn("Cliente");
    when(session.getAttribute("cuenta")).thenReturn("00100001");
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(service, never()).historialPagos(anyString(), anyString());
  }

  @Test
  void empleadoFirstVisitShowsTheRecentPayments() throws Exception {
    when(service.historialPagos("abc123", "")).thenReturn(vacio);

    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(service).historialPagos("abc123", "");
    verify(request).setAttribute("cuenta", "");
    verify(request).setAttribute("historial", vacio);
    verify(dispatcher).forward(request, response);
  }

  @Test
  void empleadoQueriesTheTypedAccount() throws Exception {
    when(request.getParameter("cuenta")).thenReturn(" 00100001 ");
    when(service.historialPagos("abc123", "00100001")).thenReturn(vacio);

    controller.doGet(request, response);

    verify(request).setAttribute("cuenta", "00100001");
    verify(request).setAttribute("historial", vacio);
  }

  @Test
  void roleDecidesNotAStrayAccountInSession() throws Exception {
    // An Empleado session that happens to hold "cuenta" still queries the typed account
    when(session.getAttribute("cuenta")).thenReturn("00100001");
    when(request.getParameter("cuenta")).thenReturn("00200002");
    when(service.historialPagos("abc123", "00200002")).thenReturn(vacio);

    controller.doGet(request, response);

    verify(service).historialPagos("abc123", "00200002");
    verify(service, never()).historialPagos("abc123", "00100001");
    verify(request).setAttribute("cuenta", "00200002");
  }

  @Test
  void clienteAlwaysQueriesTheOwnAccount() throws Exception {
    givenCliente();
    when(request.getParameter("cuenta")).thenReturn("00200002");
    when(service.historialPagos("abc123", "00100001")).thenReturn(vacio);

    controller.doGet(request, response);

    verify(service).historialPagos("abc123", "00100001");
    verify(service, never()).historialPagos("abc123", "00200002");
    verify(request).setAttribute("cuenta", "00100001");
  }

  @Test
  void serverErrorIsShownAsIs() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("99999999");
    when(service.historialPagos("abc123", "99999999"))
        .thenReturn(HistorialPagos.error(EstadosEnum.ERROR, "La cuenta no existe"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "La cuenta no existe");
    verify(request, never()).setAttribute(eq("historial"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void reversalResultIsShownOnce() throws Exception {
    Map<String, String> resultado = Map.of("tipo", "exito", "mensaje", "Pago anulado correctamente");
    when(session.getAttribute("resultadoAnulacion")).thenReturn(resultado);
    when(service.historialPagos("abc123", "")).thenReturn(vacio);

    controller.doGet(request, response);

    verify(session).removeAttribute("resultadoAnulacion");
    verify(request).setAttribute("resultado", resultado);
  }
}
