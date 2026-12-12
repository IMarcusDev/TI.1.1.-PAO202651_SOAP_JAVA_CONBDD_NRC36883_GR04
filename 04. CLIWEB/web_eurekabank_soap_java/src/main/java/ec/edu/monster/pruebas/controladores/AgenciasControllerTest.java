package ec.edu.monster.controladores;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * GET /agencias (public): the map page works with and without a session. A logged-in user
 * gets the normal layout (header + sidebar), anyone else the public one with "Iniciar sesión".
 * The page never creates a session; the agencies come from /api/agencias.
 */
class AgenciasControllerTest {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/agencias.jsp";
  private static final String VISTA_PUBLICA = "/WEB-INF/ec/edu/monster/vista/agencias-publico.jsp";

  private final AgenciasController controller = new AgenciasController();
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final RequestDispatcher privada = mock(RequestDispatcher.class);
  private final RequestDispatcher publica = mock(RequestDispatcher.class);
  private final HttpSession session = mock(HttpSession.class);

  @BeforeEach
  void setUp() {
    when(request.getRequestDispatcher(VISTA)).thenReturn(privada);
    when(request.getRequestDispatcher(VISTA_PUBLICA)).thenReturn(publica);
  }

  private void assertPublicPage() throws Exception {
    verify(publica).forward(request, response);
    verify(privada, never()).forward(request, response);
    verify(response, never()).sendRedirect(anyString());
    verify(request, never()).getSession();
    verify(request, never()).getSession(true);
  }

  @Test
  void withoutSessionShowsThePublicPage() throws Exception {
    when(request.getSession(false)).thenReturn(null);

    controller.doGet(request, response);

    assertPublicPage();
  }

  @Test
  void sessionWithoutTokenShowsThePublicPage() throws Exception {
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn(" ");

    controller.doGet(request, response);

    assertPublicPage();
  }

  @Test
  void loggedUserGetsTheNormalLayout() throws Exception {
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");

    controller.doGet(request, response);

    verify(privada).forward(request, response);
    verify(publica, never()).forward(request, response);
    verify(response, never()).sendRedirect(anyString());
  }
}
