package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.modelos.servicios.MovimientoService;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the "Mi cuenta" controller through doGet with Mockito mocks;
 * the SOAP model (MovimientoService) is injected as a mock.
 * Empleado: types any account. Cliente: only the account stored in session.
 */
class CuentaControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/cuenta.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";

  private final MovimientoService service = mock(MovimientoService.class);
  private final CuentaController controller = new CuentaController(service);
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
    when(session.getAttribute("tipoUsuario")).thenReturn("Empleado");
  }

  private void givenCliente() {
    when(session.getAttribute("tipoUsuario")).thenReturn("Cliente");
    when(session.getAttribute("cuenta")).thenReturn("00100001");
  }

  private static DatosCliente datos() {
    return new DatosCliente(EstadosEnum.OK, "Consulta de cliente exitosa",
        new DatosCliente.ClienteConsultado("Ana", "Torres", "1712345678", "Quito", "ACTIVO"),
        new HistorialCuenta.CuentaConsultada(
            "00100001", "Ana Torres", "USD", new BigDecimal("1250.00"), "ACTIVO"));
  }

  private void assertNoQuery() {
    verify(service, never()).consultarCliente(anyString(), anyString());
    verify(request, never()).setAttribute(eq("cliente"), any());
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    assertNoQuery();
  }

  @Test
  void blankTokenGoesToLogin() throws Exception {
    when(session.getAttribute("token")).thenReturn(" ");

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    assertNoQuery();
  }

  @Test
  void empleadoFirstVisitShowsOnlyTheForm() throws Exception {
    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(dispatcher).forward(request, response);
    verify(request, never()).setAttribute(eq("cuenta"), any());
    verify(request, never()).setAttribute(eq("errores"), any());
    verify(request, never()).setAttribute(eq("error"), any());
    assertNoQuery();
  }

  @Test
  void empleadoBlankAccountIsRejectedWithoutCallingTheServer() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("   ");

    controller.doGet(request, response);

    verify(request).setAttribute("cuenta", "");
    verify(request).setAttribute("errores", Map.of("cuenta", "Ingrese el número de cuenta"));
    verify(request, never()).setAttribute(eq("error"), any());
    verify(dispatcher).forward(request, response);
    assertNoQuery();
  }

  @Test
  void empleadoQueriesTheTypedAccount() throws Exception {
    DatosCliente datos = datos();
    when(request.getParameter("cuenta")).thenReturn(" 00100001 ");
    when(service.consultarCliente("abc123", "00100001")).thenReturn(datos);

    controller.doGet(request, response);

    verify(service).consultarCliente("abc123", "00100001");
    verify(request).setAttribute("cuenta", "00100001");
    verify(request).setAttribute("cliente", datos);
    verify(request, never()).setAttribute(eq("error"), any());
    verify(response).setHeader("Cache-Control", "no-store");
    verify(dispatcher).forward(request, response);
  }

  @Test
  void serverErrorIsShownAsIs() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("99999999");
    when(service.consultarCliente("abc123", "99999999"))
        .thenReturn(DatosCliente.error(EstadosEnum.ERROR, "La cuenta no existe"));

    controller.doGet(request, response);

    verify(request).setAttribute("cuenta", "99999999");
    verify(request).setAttribute("error", "La cuenta no existe");
    verify(request, never()).setAttribute(eq("cliente"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void nullAnswerShowsAGenericError() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("00100001");
    when(service.consultarCliente("abc123", "00100001")).thenReturn(null);

    controller.doGet(request, response);

    verify(request).setAttribute("error", "No se pudieron consultar los datos del cliente");
    verify(request, never()).setAttribute(eq("cliente"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void clienteAlwaysQueriesTheOwnAccount() throws Exception {
    givenCliente();
    DatosCliente datos = datos();
    when(request.getParameter("cuenta")).thenReturn("00200002");
    when(service.consultarCliente("abc123", "00100001")).thenReturn(datos);

    controller.doGet(request, response);

    verify(service).consultarCliente("abc123", "00100001");
    verify(service, never()).consultarCliente("abc123", "00200002");
    verify(request).setAttribute("cuenta", "00100001");
    verify(request).setAttribute("cliente", datos);
    verify(dispatcher).forward(request, response);
  }

  @Test
  void clienteFirstVisitQueriesWithoutAParameter() throws Exception {
    givenCliente();
    DatosCliente datos = datos();
    when(service.consultarCliente("abc123", "00100001")).thenReturn(datos);

    controller.doGet(request, response);

    verify(request).setAttribute("cliente", datos);
    verify(dispatcher).forward(request, response);
  }
}
