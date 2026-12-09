package ec.edu.monster.controladores;

import ec.edu.monster.filtros.AuthFilter;
import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.servicios.PagoQrService;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Controller of the "Historial de pagos" screen (QR payments, newest first). Read-only GET.
 * Cliente: always the account stored in session at login; the parameter is ignored.
 * Empleado: GET /historial-pagos?cuenta=X for one account; blank = the most recent payments.
 * The employee reverses a payment from this screen (POST /anular-pago); its result comes back
 * as a one-time flash message.
 */
@WebServlet(name = "HistorialPagosController", urlPatterns = {"/historial-pagos"})
public class HistorialPagosController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/historial-pagos.jsp";
  private static final String RUTA_LOGIN = "/login";

  private final transient PagoQrService pagoQrService;

  public HistorialPagosController() {
    this(new PagoQrService());
  }

  // Used by the tests to inject a mock model
  HistorialPagosController(PagoQrService pagoQrService) {
    this.pagoQrService = pagoQrService;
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

    Object resultado = session.getAttribute(AnularPagoController.FLASH);
    if (resultado != null) {
      session.removeAttribute(AnularPagoController.FLASH);
      request.setAttribute("resultado", resultado);
    }

    // A Cliente can only see their own payments: the parameter is ignored
    String cuentaCliente = cuentaCliente(session);
    String cuenta = cuentaCliente != null ? cuentaCliente : request.getParameter("cuenta");
    cuenta = cuenta == null ? "" : cuenta.strip();
    request.setAttribute("cuenta", cuenta);

    HistorialPagos historial = pagoQrService.historialPagos(token, cuenta);
    if (historial == null || historial.estado() != EstadosEnum.OK) {
      request.setAttribute("error", historial == null
          ? "No se pudo consultar el historial de pagos" : historial.mensaje());
    } else {
      request.setAttribute("historial", historial);
    }
    request.getRequestDispatcher(VISTA).forward(request, response);
  }

  // Session token, or null when there is no logged-in user
  private static String token(HttpSession session) {
    if (session == null) {
      return null;
    }
    Object token = session.getAttribute("token");
    return token instanceof String value && !value.isBlank() ? value : null;
  }

  // Account stored at login for a Cliente, or null for an employee; the role decides,
  // never the mere presence of an account in the session
  private static String cuentaCliente(HttpSession session) {
    if (!AuthFilter.ROL_CLIENTE.equals(session.getAttribute("tipoUsuario"))) {
      return null;
    }
    Object cuenta = session.getAttribute("cuenta");
    return cuenta instanceof String value && !value.isBlank() ? value : null;
  }
}
