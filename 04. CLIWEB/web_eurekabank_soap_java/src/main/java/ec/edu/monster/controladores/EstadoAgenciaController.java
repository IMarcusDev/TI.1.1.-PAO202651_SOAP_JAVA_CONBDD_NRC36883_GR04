package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Activates or deactivates an agency (employee-only, AuthFilter; CSRF checked by CsrfFilter).
 * POST /admin-agencias/estado (codigo, estado ACTIVA | INACTIVA) -> always redirects back to
 * /admin-agencias (PRG) with the result as a one-time message. An inactive agency leaves the
 * public map (MAP04). GET just goes back to the list.
 */
@WebServlet(name = "EstadoAgenciaController", urlPatterns = {"/admin-agencias/estado"})
public class EstadoAgenciaController extends HttpServlet {
  private static final String RUTA_LISTA = "/admin-agencias";
  private static final String RUTA_LOGIN = "/login";

  private final transient AgenciaService agenciaService;

  public EstadoAgenciaController() {
    this(new AgenciaService());
  }

  // Used by the tests to inject a mock model
  EstadoAgenciaController(AgenciaService agenciaService) {
    this.agenciaService = agenciaService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    response.sendRedirect(request.getContextPath() + RUTA_LISTA);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
    HttpSession session = request.getSession(false);
    String token = AdminAgenciasController.token(session);
    if (token == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }

    String codigo = request.getParameter("codigo");
    codigo = codigo == null ? "" : codigo.strip();
    String estado = request.getParameter("estado");
    if (codigo.isEmpty()) {
      flash(session, "error", "Indique la agencia");
    } else if (!Agencia.ACTIVA.equals(estado) && !Agencia.INACTIVA.equals(estado)) {
      flash(session, "error", "El estado debe ser ACTIVA o INACTIVA");
    } else {
      ResultadoAgencia resultado = agenciaService.cambiarEstadoAgencia(token, codigo, estado);
      if (resultado == null) {
        flash(session, "error", "No se pudo cambiar el estado de la agencia");
      } else {
        flash(session, resultado.estado() == EstadosEnum.OK ? "exito" : "error", resultado.mensaje());
      }
    }
    // Post/Redirect/Get: a browser refresh never repeats the change
    response.sendRedirect(request.getContextPath() + RUTA_LISTA);
  }

  private static void flash(HttpSession session, String tipo, String mensaje) {
    session.setAttribute(AdminAgenciasController.FLASH,
        Map.of("tipo", tipo, "mensaje", mensaje == null ? "" : mensaje));
  }
}
