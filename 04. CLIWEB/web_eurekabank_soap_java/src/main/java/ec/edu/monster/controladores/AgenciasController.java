package ec.edu.monster.controladores;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Controller of the "Agencias y rutas" map (public, S19: not mapped by AuthFilter).
 * GET /agencias -> the map page; a logged-in user gets the normal layout (header + sidebar),
 * anyone else the public one with an "Iniciar sesión" link. It never creates a session.
 * The agencies are loaded by the browser from /api/agencias (js/agencias.js); the client's
 * location stays in the browser and is only sent to the routing service (OSRM).
 */
@WebServlet(name = "AgenciasController", urlPatterns = {"/agencias"})
public class AgenciasController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/agencias.jsp";
  private static final String VISTA_PUBLICA = "/WEB-INF/ec/edu/monster/vista/agencias-publico.jsp";

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    // getSession(false): a visitor without login must not get a session
    boolean conSesion = AdminAgenciasController.token(request.getSession(false)) != null;
    response.setHeader("Cache-Control", "no-store");
    request.getRequestDispatcher(conSesion ? VISTA : VISTA_PUBLICA).forward(request, response);
  }
}
