package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import ec.edu.monster.modelos.servicios.ConversionService;
import ec.edu.monster.modelos.servicios.MovimientoService;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

// revisado y aprobado por Marcos Escobar
/**
 * Tests the "Conversión de moneda" controller (ECUD10) through doGet with Mockito mocks: the
 * amount is chosen by the user and the conversion is calculated by the server (convertirMonto).
 * Empleado: types any account. Cliente: only the account stored in session.
 */
class ConversionControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/conversion.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final ListaMonedas MONEDAS = new ListaMonedas(
      ec.edu.monster.ws.conversion.EstadosEnum.OK, "Consulta de monedas exitosa",
      List.of(new ListaMonedas.Moneda("EUR", "Euro"), new ListaMonedas.Moneda("GBP", "Libra esterlina")));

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
    when(conversionService.listarMonedas()).thenReturn(MONEDAS);
  }

  private void givenCliente() {
    when(session.getAttribute("tipoUsuario")).thenReturn("Cliente");
    when(session.getAttribute("cuenta")).thenReturn("00100001");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(new DatosCliente(
        EstadosEnum.OK, "Consulta de cliente exitosa",
        new DatosCliente.ClienteConsultado("Ana", "Torres", "1700000001", "Quito", "ACTIVO"),
        new HistorialCuenta.CuentaConsultada("00100001", "Ana Torres", "USD", new BigDecimal("500.00"), "ACTIVO")));
  }

  private void givenForm(String cuenta, String importe, String moneda) {
    when(request.getParameter("cuenta")).thenReturn(cuenta);
    when(request.getParameter("importe")).thenReturn(importe);
    when(request.getParameter("moneda")).thenReturn(moneda);
  }

  private static ResultadoConversion ok() {
    return new ResultadoConversion(ec.edu.monster.ws.conversion.EstadosEnum.OK,
        "Conversión realizada correctamente", new Conversion(new BigDecimal("20.00"), "USD", "EUR",
            new BigDecimal("0.92404"), new BigDecimal("18.48"), "2026-12-12", new BigDecimal("480.00"),
            "Frankfurter"));
  }

  @SuppressWarnings("unchecked")
  private Map<String, String> errores() {
    ArgumentCaptor<Map<String, String>> captor = ArgumentCaptor.forClass(Map.class);
    verify(request).setAttribute(eq("errores"), captor.capture());
    return captor.getValue();
  }

  @Test
  void withoutSessionRedirectsToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(conversionService, never()).listarMonedas();
  }

  @Test
  void firstVisitShowsTheServerCurrenciesAndDoesNotConvert() throws Exception {
    controller.doGet(request, response);

    verify(request).setAttribute("monedas", MONEDAS.getMonedas());
    verify(conversionService, never()).convertirMonto(anyString(), anyString(), any(), anyString());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void currenciesUnavailableShowTheServerMessage() throws Exception {
    when(conversionService.listarMonedas()).thenReturn(ListaMonedas.error(
        ec.edu.monster.ws.conversion.EstadosEnum.ERROR, ConversionService.SIN_CONEXION));

    controller.doGet(request, response);

    verify(request).setAttribute("error", ConversionService.SIN_CONEXION);
    verify(dispatcher).forward(request, response);
  }

  @Test
  void empleadoConvertsTheChosenAmountOfTheTypedAccount() throws Exception {
    givenForm(" 00100001 ", "20", "EUR");
    when(conversionService.convertirMonto("abc123", "00100001", new BigDecimal("20"), "EUR")).thenReturn(ok());

    controller.doGet(request, response);

    verify(request).setAttribute("conversion", ok().conversion());
    verify(request, never()).setAttribute(eq("error"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void clienteAlwaysConvertsFromItsOwnAccountAndSeesItsBalance() throws Exception {
    givenCliente();
    givenForm("00100002", "20,00", "EUR");
    when(conversionService.convertirMonto("abc123", "00100001", new BigDecimal("20.00"), "EUR")).thenReturn(ok());

    controller.doGet(request, response);

    verify(conversionService).convertirMonto("abc123", "00100001", new BigDecimal("20.00"), "EUR");
    verify(request).setAttribute(eq("datos"), any(DatosCliente.class));
    verify(request).setAttribute("cuenta", "00100001");
  }

  @Test
  void invalidAmountIsRejectedWithoutCallingTheServer() throws Exception {
    givenForm("00100001", "20.555", "EUR");

    controller.doGet(request, response);

    assertEquals("El importe debe ser mayor que cero y tener como máximo dos decimales",
        errores().get("importe"));
    verify(conversionService, never()).convertirMonto(anyString(), anyString(), any(), anyString());
  }

  @Test
  void missingAccountAndCurrencyAreReported() throws Exception {
    givenForm("  ", "10", "");

    controller.doGet(request, response);

    Map<String, String> errores = errores();
    assertEquals("Ingrese el número de cuenta", errores.get("cuenta"));
    assertEquals("Seleccione la moneda de destino", errores.get("moneda"));
  }

  @Test
  void serverErrorKeepsTheFormData() throws Exception {
    givenForm("00100001", "900", "EUR");
    when(conversionService.convertirMonto("abc123", "00100001", new BigDecimal("900"), "EUR"))
        .thenReturn(ResultadoConversion.error(ec.edu.monster.ws.conversion.EstadosEnum.ERROR,
            "El importe supera el saldo disponible"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "El importe supera el saldo disponible");
    verify(request).setAttribute("importe", "900");
    verify(request).setAttribute("moneda", "EUR");
    verify(request, never()).setAttribute(eq("conversion"), any());
  }

  @Test
  void rateUnavailableShowsTheEcudMessage() throws Exception {
    givenForm("00100001", "20", "GBP");
    when(conversionService.convertirMonto("abc123", "00100001", new BigDecimal("20"), "GBP"))
        .thenReturn(ResultadoConversion.error(ec.edu.monster.ws.conversion.EstadosEnum.ERROR,
            "No fue posible obtener el tipo de cambio, intente más tarde"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "No fue posible obtener el tipo de cambio, intente más tarde");
  }

  // ---------- revisado y aprobado por Marcos Escobar: currency of the account ----------

  @Test
  void clienteInEurDoesNotSeeEurAsTarget() throws Exception {
    givenCliente();
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(new DatosCliente(
        EstadosEnum.OK, "Consulta de cliente exitosa",
        new DatosCliente.ClienteConsultado("Lucía", "Paredes", "1700000002", "Quito", "ACTIVO"),
        new HistorialCuenta.CuentaConsultada("00100001", "Lucía Paredes", "EUR", new BigDecimal("267.25"), "ACTIVO")));

    controller.doGet(request, response);

    verify(request).setAttribute("monedaCuenta", "EUR");
    verify(request).setAttribute("monedas", List.of(new ListaMonedas.Moneda("GBP", "Libra esterlina")));
  }

  @Test
  void clienteInJpyCannotConvertDecimals() throws Exception {
    givenCliente();
    when(session.getAttribute("moneda")).thenReturn("JPY");
    when(movimientoService.consultarCliente("abc123", "00100001")).thenReturn(null);
    givenForm(null, "100.50", "USD");

    controller.doGet(request, response);

    assertEquals("El importe en JPY no admite decimales", errores().get("importe"));
    verify(conversionService, never()).convertirMonto(anyString(), anyString(), any(), anyString());
  }

  @Test
  void employeeSeesEveryCurrency() throws Exception {
    controller.doGet(request, response);

    verify(request).setAttribute("monedas", MONEDAS.getMonedas());
    verify(request, never()).setAttribute(eq("monedaCuenta"), any());
  }
}
