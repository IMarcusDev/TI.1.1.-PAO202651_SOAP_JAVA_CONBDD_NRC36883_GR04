package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.integration.MonedaNoSoportadaException;
import ec.edu.monster.integration.ServicioNoDisponibleException;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.modelos.servicios.ConversionService;
import ec.edu.monster.modelos.servicios.MovimientoService;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the "Conversión de saldo" controller through doGet with Mockito mocks.
 * Both models are mocks: the SOAP one gives the balance, the rates one converts it.
 * Empleado: types any account. Cliente: only the account stored in session.
 */
class ConversionControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/conversion.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final List<String> MONEDAS = List.of("EUR", "GBP");
  private static final BigDecimal SALDO = new BigDecimal("1250.00");

  private final MovimientoService movimientoService = mock(MovimientoService.class);
  private final ConversionService conversionService = mock(ConversionService.class);
  private final ConversionController controller =
      new ConversionController(movimientoService, conversionService);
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
    when(conversionService.getMonedas()).thenReturn(MONEDAS);
  }

  private void givenCliente() {
    when(session.getAttribute("tipoUsuario")).thenReturn("Cliente");
    when(session.getAttribute("cuenta")).thenReturn("00100001");
  }

  private static DatosCliente datos() {
    return new DatosCliente(EstadosEnum.OK, "Consulta de cliente exitosa",
        new DatosCliente.ClienteConsultado("Ana", "Torres", "1700000001", "Quito", "ACTIVO"),
        new HistorialCuenta.CuentaConsultada("00100001", "Ana Torres", "USD", SALDO, "ACTIVO"));
  }

  private static Conversion conversion() {
    return new Conversion("USD", "EUR", new BigDecimal("0.92288"), SALDO,
        new BigDecimal("1153.60"), LocalDate.of(2026, 12, 8), false);
  }

  private void assertNoConversion() {
    verify(conversionService, never()).convertir(any(), anyString());
    verify(request, never()).setAttribute(eq("conversion"), any());
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(movimientoService, never()).consultarCliente(anyString(), anyString());
    assertNoConversion();
  }

  @Test
  void blankTokenGoesToLogin() throws Exception {
    when(session.getAttribute("token")).thenReturn(" ");

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    assertNoConversion();
  }

  @Test
  void firstVisitShowsOnlyTheFormWithTheOfferedCurrencies() throws Exception {
    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("monedas", MONEDAS);
    verify(request, never()).setAttribute(eq("errores"), any());
    verify(request, never()).setAttribute(eq("error"), any());
    verify(movimientoService, never()).consultarCliente(anyString(), anyString());
    verify(dispatcher).forward(request, response);
    assertNoConversion();
  }

  @Test
  void blankAccountAndCurrencyAreRejectedWithoutCallingAnyService() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("  ");
    when(request.getParameter("moneda")).thenReturn("");

    controller.doGet(request, response);

    verify(request).setAttribute("errores", Map.of(
        "cuenta", "Ingrese el número de cuenta",
        "moneda", "Seleccione la moneda de destino"));
    verify(movimientoService, never()).consultarCliente(anyString(), anyString());
    verify(dispatcher).forward(request, response);
    assertNoConversion();
  }

  @Test
  void empleadoConvertsTheBalanceOfTheTypedAccount() throws Exception {
    DatosCliente datos = datos();
    Conversion conversion = conversion();
    when(request.getParameter("cuenta")).thenReturn(" 00100001 ");
    when(request.getParameter("moneda")).thenReturn("EUR");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(datos);
    when(conversionService.convertir(SALDO, "EUR")).thenReturn(conversion);

    controller.doGet(request, response);

    verify(request).setAttribute("cuenta", "00100001");
    verify(request).setAttribute("moneda", "EUR");
    verify(request).setAttribute("datos", datos);
    verify(request).setAttribute("conversion", conversion);
    verify(request, never()).setAttribute(eq("error"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void serverErrorIsShownAsIsAndNothingIsConverted() throws Exception {
    when(request.getParameter("cuenta")).thenReturn("99999999");
    when(request.getParameter("moneda")).thenReturn("EUR");
    when(movimientoService.consultarCliente("abc123", "99999999"))
        .thenReturn(DatosCliente.error(EstadosEnum.ERROR, "La cuenta no existe"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "La cuenta no existe");
    verify(request, never()).setAttribute(eq("datos"), any());
    verify(dispatcher).forward(request, response);
    assertNoConversion();
  }

  @Test
  void ratesServiceDownShowsItsMessageAndKeepsTheBalance() throws Exception {
    DatosCliente datos = datos();
    when(request.getParameter("cuenta")).thenReturn("00100001");
    when(request.getParameter("moneda")).thenReturn("EUR");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(datos);
    when(conversionService.convertir(SALDO, "EUR")).thenThrow(new ServicioNoDisponibleException(
        "El servicio de tasas de cambio no está disponible, intente más tarde"));

    controller.doGet(request, response);

    verify(request).setAttribute("datos", datos);
    verify(request).setAttribute("error",
        "El servicio de tasas de cambio no está disponible, intente más tarde");
    verify(request, never()).setAttribute(eq("conversion"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void unsupportedCurrencyShowsItsMessage() throws Exception {
    MonedaNoSoportadaException e = new MonedaNoSoportadaException("XXX");
    when(request.getParameter("cuenta")).thenReturn("00100001");
    when(request.getParameter("moneda")).thenReturn("XXX");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(datos());
    when(conversionService.convertir(SALDO, "XXX")).thenThrow(e);

    controller.doGet(request, response);

    verify(request).setAttribute("error", e.getMessage());
    verify(request, never()).setAttribute(eq("conversion"), any());
  }

  @Test
  void clienteAlwaysConvertsTheOwnAccount() throws Exception {
    givenCliente();
    when(request.getParameter("cuenta")).thenReturn("00200002");
    when(request.getParameter("moneda")).thenReturn("EUR");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(datos());
    when(conversionService.convertir(SALDO, "EUR")).thenReturn(conversion());

    controller.doGet(request, response);

    verify(movimientoService).consultarCliente("abc123", "00100001");
    verify(movimientoService, never()).consultarCliente("abc123", "00200002");
    verify(request).setAttribute("cuenta", "00100001");
    verify(dispatcher).forward(request, response);
  }

  @Test
  void clienteFirstVisitShowsTheFormWithoutQuerying() throws Exception {
    givenCliente();

    controller.doGet(request, response);

    verify(request).setAttribute("monedas", MONEDAS);
    verify(movimientoService, never()).consultarCliente(anyString(), anyString());
    verify(dispatcher).forward(request, response);
    assertNoConversion();
  }
}
