package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the "Administrar agencias" controller (Empleado) with Mockito mocks; the SOAP model
 * (AgenciaService) is a mock. GET lists every agency with its state, POST registers one (PRG).
 */
class AdminAgenciasControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/admin-agencias.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";

  private final AgenciaService service = mock(AgenciaService.class);
  private final AdminAgenciasController controller = new AdminAgenciasController(service);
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

  private static ListaAgencias lista() {
    return new ListaAgencias(EstadosEnum.OK, "Consulta de agencias exitosa", List.of(
        new Agencia(1, "AGE001", "Agencia Centro", "Av. Amazonas", "Quito", "Pichincha", "", "",
            new BigDecimal("-0.2201640"), new BigDecimal("-78.5123270"), "", "", "ACTIVA", "cajero",
            "01/12/2026 08:00")));
  }

  private void givenForm(String codigo, String nombre, String direccion, String ciudad, String provincia,
      String telefono, String correo, String latitud, String longitud, String horario, String servicios) {
    when(request.getParameter("codigo")).thenReturn(codigo);
    when(request.getParameter("nombre")).thenReturn(nombre);
    when(request.getParameter("direccion")).thenReturn(direccion);
    when(request.getParameter("ciudad")).thenReturn(ciudad);
    when(request.getParameter("provincia")).thenReturn(provincia);
    when(request.getParameter("telefono")).thenReturn(telefono);
    when(request.getParameter("correo")).thenReturn(correo);
    when(request.getParameter("latitud")).thenReturn(latitud);
    when(request.getParameter("longitud")).thenReturn(longitud);
    when(request.getParameter("horario")).thenReturn(horario);
    when(request.getParameter("servicios")).thenReturn(servicios);
  }

  private void assertNotRegistered() {
    verify(service, never()).registrarAgencia(anyString(), anyString(), anyString(), anyString(),
        anyString(), anyString(), anyString(), anyString(), any(), any(), anyString(), anyString());
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);
    controller.doPost(request, response);

    verify(response, times(2)).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(service, never()).listarAgencias(anyString());
    assertNotRegistered();
  }

  @Test
  void getListsEveryAgency() throws Exception {
    ListaAgencias lista = lista();
    when(service.listarAgencias("abc123")).thenReturn(lista);

    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("lista", lista);
    verify(request, never()).setAttribute(eq("error"), any());
    verify(request, never()).setAttribute(eq("resultado"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void getShowsTheListErrorAsIs() throws Exception {
    when(service.listarAgencias("abc123")).thenReturn(
        ListaAgencias.error(EstadosEnum.ERROR, "Operación no permitida para su perfil"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "Operación no permitida para su perfil");
    verify(request, never()).setAttribute(eq("lista"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void getShowsTheFlashResultOnce() throws Exception {
    Map<String, String> resultado = Map.of("tipo", "exito", "mensaje", "Agencia registrada correctamente");
    when(session.getAttribute("resultadoAgencia")).thenReturn(resultado);
    when(service.listarAgencias("abc123")).thenReturn(lista());

    controller.doGet(request, response);

    verify(session).removeAttribute("resultadoAgencia");
    verify(request).setAttribute("resultado", resultado);
    verify(dispatcher).forward(request, response);
  }

  @Test
  void postWithInvalidFieldsIsRejectedWithoutCallingTheServer() throws Exception {
    givenForm("AGE1", " ", "Dir", "Quito", "Pichincha", "", "", "0", "0", "", "");
    when(service.listarAgencias("abc123")).thenReturn(lista());

    controller.doPost(request, response);

    verify(request).setAttribute("errores", Map.of(
        "codigo", "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)",
        "nombre", "Ingrese el nombre de la agencia",
        "latitud", "Las coordenadas no pueden ser 0, 0"));
    verify(request).setAttribute(eq("valores"), any());
    verify(request).setAttribute(eq("lista"), any());
    verify(response, never()).sendRedirect(anyString());
    verify(dispatcher).forward(request, response);
    assertNotRegistered();
  }

  @Test
  void postRegistersTheNormalizedValuesAndRedirects() throws Exception {
    givenForm(" age006 ", " Agencia Valle ", "Av. Ilaló", "Sangolquí", "Pichincha", " 022111222 ",
        "valle@eurekabank.ec", "-0.292", " -78.459 ", "L-V 09:00-17:00", "Depósitos");
    when(service.registrarAgencia("abc123", "AGE006", "Agencia Valle", "Av. Ilaló", "Sangolquí",
        "Pichincha", "022111222", "valle@eurekabank.ec", new BigDecimal("-0.292"),
        new BigDecimal("-78.459"), "L-V 09:00-17:00", "Depósitos"))
        .thenReturn(new ResultadoAgencia(EstadosEnum.OK, "Agencia registrada correctamente", null));

    controller.doPost(request, response);

    verify(session).setAttribute("resultadoAgencia",
        Map.of("tipo", "exito", "mensaje", "Agencia registrada correctamente"));
    verify(response).sendRedirect(CTX + "/admin-agencias");
    verify(dispatcher, never()).forward(request, response);
  }

  @Test
  void postServerErrorIsShownAsIsKeepingTheValues() throws Exception {
    givenForm("AGE001", "Otra", "Dir", "Quito", "Pichincha", "", "", "-0.2", "-78.5", "", "");
    when(service.registrarAgencia("abc123", "AGE001", "Otra", "Dir", "Quito", "Pichincha", "", "",
        new BigDecimal("-0.2"), new BigDecimal("-78.5"), "", ""))
        .thenReturn(ResultadoAgencia.error(EstadosEnum.ERROR, "El código de agencia ya existe"));
    when(service.listarAgencias("abc123")).thenReturn(lista());

    controller.doPost(request, response);

    verify(request).setAttribute("error", "El código de agencia ya existe");
    verify(request).setAttribute(eq("valores"), eq(Map.ofEntries(Map.entry("codigo", "AGE001"),
        Map.entry("nombre", "Otra"), Map.entry("direccion", "Dir"), Map.entry("ciudad", "Quito"),
        Map.entry("provincia", "Pichincha"), Map.entry("telefono", ""), Map.entry("correo", ""),
        Map.entry("latitud", "-0.2"), Map.entry("longitud", "-78.5"), Map.entry("horario", ""),
        Map.entry("servicios", ""))));
    verify(session, never()).setAttribute(eq("resultadoAgencia"), any());
    verify(response, never()).sendRedirect(anyString());
    verify(dispatcher).forward(request, response);
  }
}
