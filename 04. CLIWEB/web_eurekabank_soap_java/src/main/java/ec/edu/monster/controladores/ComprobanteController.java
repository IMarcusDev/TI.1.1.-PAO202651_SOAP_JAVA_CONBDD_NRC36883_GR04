package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.modelos.servicios.PagoQrService;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Electronic receipt of a QR payment: GET /comprobante?referencia=PQR-...
 * Both roles; the server only returns a Cliente's own payments. Read-only, printable.
 * Right after paying (PagoQrController), the message and the new balance of that payment are
 * shown once: the new balance only comes in the payment answer.
 */
@WebServlet(name = "ComprobanteController", urlPatterns = {"/comprobante"})
public class ComprobanteController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/comprobante.jsp";
  private static final String RUTA_LOGIN = "/login";
  private static final String REFERENCIA_VACIA = "Indique la referencia del pago";

  private final transient PagoQrService pagoQrService;

  public ComprobanteController() {
    this(new PagoQrService());
  }

  // Used by the tests to inject a mock model
  ComprobanteController(PagoQrService pagoQrService) {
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

    String referencia = request.getParameter("referencia");
    referencia = referencia == null ? "" : referencia.strip();
    Object flash = session.getAttribute(PagoQrController.FLASH);
    if (flash != null) {
      session.removeAttribute(PagoQrController.FLASH);
      // Only the flash of the payment being shown
      if (flash instanceof Map<?, ?> datos && referencia.equals(datos.get("referencia"))) {
        request.setAttribute("exito", datos.get("mensaje"));
        request.setAttribute("nuevoSaldo", datos.get("nuevoSaldo"));
      }
    }

    if (referencia.isEmpty()) {
      request.setAttribute("error", REFERENCIA_VACIA);
      render(request, response);
      return;
    }

    ResultadoPago resultado = pagoQrService.consultarPago(token, referencia);
    if (resultado == null || resultado.estado() != EstadosEnum.OK || resultado.getPago() == null) {
      request.setAttribute("error", resultado == null
          ? "No se pudo consultar el pago" : resultado.mensaje());
    } else {
      request.setAttribute("pago", resultado.getPago());
    }
    render(request, response);
  }

  private static void render(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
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
}
