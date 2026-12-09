package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.Establecimiento;
import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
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
 * Tests the "Establecimientos" controller (Empleado) with Mockito mocks; the SOAP model
 * (PagoQrService) is a mock. GET lists the merchants, POST registers one (PRG).
 */
class EstablecimientosControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/establecimientos.jsp";
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

  private final PagoQrService service = mock(PagoQrService.class);
  private final EstablecimientosController controller = new EstablecimientosController(service);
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

  private static ListaEstablecimientos lista() {
    return new ListaEstablecimientos(EstadosEnum.OK, "Consulta de establecimientos exitosa", List.of(
        new Establecimiento(1, "Supermercado TuMonster", "1790012345001", "Quito", "", "",
            "00100005", "ACTIVO", "cajero", "01/12/2026 08:00", QR)));
  }

  private void givenForm(String nombre, String ruc, String direccion, String telefono,
      String correo, String cuenta) {
    when(request.getParameter("nombre")).thenReturn(nombre);
    when(request.getParameter("ruc")).thenReturn(ruc);
    when(request.getParameter("direccion")).thenReturn(direccion);
    when(request.getParameter("telefono")).thenReturn(telefono);
    when(request.getParameter("correo")).thenReturn(correo);
    when(request.getParameter("cuentaReceptora")).thenReturn(cuenta);
  }

  private void assertNotRegistered() {
    verify(service, never()).registrarEstablecimiento(
        anyString(), anyString(), anyString(), anyString(), anyString(), anyString(), anyString());
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);
    controller.doPost(request, response);

    verify(response, org.mockito.Mockito.times(2)).sendRedirect(CTX + "/login");
    verify(dispatcher, never()).forward(request, response);
    verify(service, never()).listarEstablecimientos(anyString());
    assertNotRegistered();
  }

  @Test
  void getListsTheMerchants() throws Exception {
    ListaEstablecimientos lista = lista();
    when(service.listarEstablecimientos("abc123")).thenReturn(lista);

    controller.doGet(request, response);

    verify(response).setHeader("Cache-Control", "no-store");
    verify(request).setAttribute("lista", lista);
    verify(request, never()).setAttribute(eq("error"), any());
    verify(request, never()).setAttribute(eq("exito"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void getShowsTheListErrorAsIs() throws Exception {
    when(service.listarEstablecimientos("abc123")).thenReturn(
        ListaEstablecimientos.error(EstadosEnum.ERROR, "Operación no permitida para su perfil"));

    controller.doGet(request, response);

    verify(request).setAttribute("error", "Operación no permitida para su perfil");
    verify(request, never()).setAttribute(eq("lista"), any());
    verify(dispatcher).forward(request, response);
  }

  @Test
  void getShowsTheFlashMessageOnceAfterRegistering() throws Exception {
    when(session.getAttribute("mensajeEstablecimiento")).thenReturn("Establecimiento registrado correctamente");
    when(service.listarEstablecimientos("abc123")).thenReturn(lista());

    controller.doGet(request, response);

    verify(session).removeAttribute("mensajeEstablecimiento");
    verify(request).setAttribute("exito", "Establecimiento registrado correctamente");
    verify(dispatcher).forward(request, response);
  }

  @Test
  void postWithMissingFieldsIsRejectedWithoutCallingTheServer() throws Exception {
    givenForm(" ", "123", "", null, "", "");
    when(service.listarEstablecimientos("abc123")).thenReturn(lista());

    controller.doPost(request, response);

    verify(request).setAttribute("errores", Map.of(
        "nombre", "Ingrese el nombre del establecimiento",
        "ruc", "El RUC debe tener 13 dígitos",
        "direccion", "Ingrese la dirección",
        "cuentaReceptora", "Ingrese la cuenta receptora"));
    verify(request).setAttribute(eq("valores"), any());
    verify(request).setAttribute(eq("lista"), any());
    verify(response, never()).sendRedirect(anyString());
    verify(dispatcher).forward(request, response);
    assertNotRegistered();
  }

  @Test
  void postRegistersTheTrimmedValuesAndRedirects() throws Exception {
    givenForm(" Farmacia Sana ", "1790099999001", "Av. Colón", " 022999888 ", "info@sana.ec", " 00100006 ");
    when(service.registrarEstablecimiento("abc123", "Farmacia Sana", "1790099999001", "Av. Colón",
        "022999888", "info@sana.ec", "00100006")).thenReturn(new RegistroEstablecimiento(
            EstadosEnum.OK, "Establecimiento registrado correctamente", null));

    controller.doPost(request, response);

    verify(session).setAttribute("mensajeEstablecimiento", "Establecimiento registrado correctamente");
    verify(response).sendRedirect(CTX + "/establecimientos");
    verify(dispatcher, never()).forward(request, response);
  }

  @Test
  void postServerErrorIsShownAsIsKeepingTheValues() throws Exception {
    givenForm("Otro", "1790012345001", "Quito", "", "", "00100007");
    when(service.registrarEstablecimiento("abc123", "Otro", "1790012345001", "Quito", "", "", "00100007"))
        .thenReturn(RegistroEstablecimiento.error(EstadosEnum.ERROR, "Ya existe un establecimiento con ese RUC"));
    when(service.listarEstablecimientos("abc123")).thenReturn(lista());

    controller.doPost(request, response);

    verify(request).setAttribute("error", "Ya existe un establecimiento con ese RUC");
    verify(request).setAttribute("valores", Map.of("nombre", "Otro", "ruc", "1790012345001",
        "direccion", "Quito", "telefono", "", "correo", "", "cuentaReceptora", "00100007"));
    verify(session, never()).setAttribute(eq("mensajeEstablecimiento"), any());
    verify(response, never()).sendRedirect(anyString());
    verify(dispatcher).forward(request, response);
  }
}
