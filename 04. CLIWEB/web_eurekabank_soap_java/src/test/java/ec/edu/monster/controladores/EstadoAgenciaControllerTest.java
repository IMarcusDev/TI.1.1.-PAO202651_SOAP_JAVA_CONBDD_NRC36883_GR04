package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * POST /admin-agencias/estado (Empleado): activates or deactivates an agency and always
 * redirects back to /admin-agencias (PRG) with the result as a one-time flash message.
 */
class EstadoAgenciaControllerTest {
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String FLASH = "resultadoAgencia";

  private final AgenciaService service = mock(AgenciaService.class);
  private final EstadoAgenciaController controller = new EstadoAgenciaController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final HttpSession session = mock(HttpSession.class);

  @BeforeEach
  void setUp() {
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");
  }

  private void givenForm(String codigo, String estado) {
    when(request.getParameter("codigo")).thenReturn(codigo);
    when(request.getParameter("estado")).thenReturn(estado);
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);
    givenForm("AGE001", "INACTIVA");

    controller.doPost(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(service, never()).cambiarEstadoAgencia(anyString(), anyString(), anyString());
  }

  @Test
  void getGoesBackToTheList() throws Exception {
    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/admin-agencias");
    verify(service, never()).cambiarEstadoAgencia(anyString(), anyString(), anyString());
  }

  @Test
  void deactivatesAndRedirectsWithTheServerMessage() throws Exception {
    givenForm(" AGE001 ", "INACTIVA");
    when(service.cambiarEstadoAgencia("abc123", "AGE001", "INACTIVA")).thenReturn(
        new ResultadoAgencia(EstadosEnum.OK, "Estado de la agencia actualizado correctamente", null));

    controller.doPost(request, response);

    verify(session).setAttribute(FLASH,
        Map.of("tipo", "exito", "mensaje", "Estado de la agencia actualizado correctamente"));
    verify(response).sendRedirect(CTX + "/admin-agencias");
  }

  @Test
  void serverErrorIsShownAsIs() throws Exception {
    givenForm("AGE777", "ACTIVA");
    when(service.cambiarEstadoAgencia("abc123", "AGE777", "ACTIVA"))
        .thenReturn(ResultadoAgencia.error(EstadosEnum.ERROR, "La agencia no existe"));

    controller.doPost(request, response);

    verify(session).setAttribute(FLASH, Map.of("tipo", "error", "mensaje", "La agencia no existe"));
    verify(response).sendRedirect(CTX + "/admin-agencias");
  }

  @Test
  void missingCodeIsRejectedWithoutCallingTheServer() throws Exception {
    givenForm(" ", "ACTIVA");

    controller.doPost(request, response);

    verify(session).setAttribute(FLASH, Map.of("tipo", "error", "mensaje", "Indique la agencia"));
    verify(response).sendRedirect(CTX + "/admin-agencias");
    verify(service, never()).cambiarEstadoAgencia(anyString(), anyString(), anyString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "activa", "BORRADA"})
  void unknownStateIsRejectedWithoutCallingTheServer(String estado) throws Exception {
    givenForm("AGE001", estado);

    controller.doPost(request, response);

    verify(session).setAttribute(FLASH,
        Map.of("tipo", "error", "mensaje", "El estado debe ser ACTIVA o INACTIVA"));
    verify(response).sendRedirect(CTX + "/admin-agencias");
    verify(service, never()).cambiarEstadoAgencia(anyString(), anyString(), anyString());
  }
}
