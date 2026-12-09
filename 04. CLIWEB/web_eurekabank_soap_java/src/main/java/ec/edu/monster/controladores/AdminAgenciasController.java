package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Controller of the "Administrar agencias" screen (employee-only, AuthFilter): every agency,
 * active or not, and the registration form. Activation is handled by EstadoAgenciaController.
 * GET  /admin-agencias -> registration form + list of agencies (+ one-time result message)
 * POST /admin-agencias -> validates, registers and redirects (PRG) with a one-time message
 * Server errors are shown as the server sends them.
 */
@WebServlet(name = "AdminAgenciasController", urlPatterns = {"/admin-agencias"})
public class AdminAgenciasController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/admin-agencias.jsp";
  private static final String RUTA = "/admin-agencias";
  private static final String RUTA_LOGIN = "/login";
  // Session flash key shared with EstadoAgenciaController: {tipo: exito | error, mensaje}
  static final String FLASH = "resultadoAgencia";

  private final transient AgenciaService agenciaService;

  public AdminAgenciasController() {
    this(new AgenciaService());
  }

  // Used by the tests to inject a mock model
  AdminAgenciasController(AgenciaService agenciaService) {
    this.agenciaService = agenciaService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    String token = token(session);
    if (token == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }
    response.setHeader("Cache-Control", "no-store");

    Object resultado = session.getAttribute(FLASH);
    if (resultado != null) {
      session.removeAttribute(FLASH);
      request.setAttribute("resultado", resultado);
    }
    listar(request, token);
    render(request, response);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    String token = token(session);
    if (token == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }
    response.setHeader("Cache-Control", "no-store");

    AgenciaForm form = new AgenciaForm(request.getParameter("codigo"), request.getParameter("nombre"),
        request.getParameter("direccion"), request.getParameter("ciudad"), request.getParameter("provincia"),
        request.getParameter("telefono"), request.getParameter("correo"), request.getParameter("latitud"),
        request.getParameter("longitud"), request.getParameter("horario"), request.getParameter("servicios"));
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showForm(request, response, token, form);
      return;
    }

    ResultadoAgencia resultado = agenciaService.registrarAgencia(token, form.getCodigo(), form.getNombre(),
        form.getDireccion(), form.getCiudad(), form.getProvincia(), form.getTelefono(), form.getCorreo(),
        form.getLatitud(), form.getLongitud(), form.getHorario(), form.getServicios());
    if (resultado == null || resultado.estado() != EstadosEnum.OK) {
      request.setAttribute("error", resultado == null ? "No se pudo registrar la agencia" : resultado.mensaje());
      showForm(request, response, token, form);
      return;
    }

    session.setAttribute(FLASH, Map.of("tipo", "exito", "mensaje", resultado.mensaje()));
    // Post/Redirect/Get: a browser refresh never registers the agency twice
    response.sendRedirect(request.getContextPath() + RUTA);
  }

  // Form again with the typed values, plus the list below it
  private void showForm(HttpServletRequest request, HttpServletResponse response, String token,
      AgenciaForm form) throws ServletException, IOException {
    request.setAttribute("valores", form.getValores());
    listar(request, token);
    render(request, response);
  }

  private void listar(HttpServletRequest request, String token) {
    ListaAgencias lista = agenciaService.listarAgencias(token);
    if (lista == null || lista.estado() != EstadosEnum.OK) {
      // A previous registration error has priority over the list error
      if (request.getAttribute("error") == null) {
        request.setAttribute("error", lista == null ? "No se pudieron consultar las agencias" : lista.mensaje());
      }
    } else {
      request.setAttribute("lista", lista);
    }
  }

  private static void render(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    request.getRequestDispatcher(VISTA).forward(request, response);
  }

  // Session token, or null when there is no logged-in user
  static String token(HttpSession session) {
    if (session == null) {
      return null;
    }
    Object token = session.getAttribute("token");
    return token instanceof String value && !value.isBlank() ? value : null;
  }
}
