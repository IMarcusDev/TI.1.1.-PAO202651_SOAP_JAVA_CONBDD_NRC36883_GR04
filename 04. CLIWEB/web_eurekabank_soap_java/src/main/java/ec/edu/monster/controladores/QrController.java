package ec.edu.monster.controladores;

import ec.edu.monster.modelos.servicios.CodigoQrService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * GET /qr.png?contenido=EUREKABANK|PAY|&lt;uuid&gt; -> the merchant's payment QR as a PNG image
 * (employee-only, AuthFilter). Only that format is drawn: anything else is a 400, so this
 * servlet cannot be used to render arbitrary content.
 */
@WebServlet(name = "QrController", urlPatterns = {"/qr.png"})
public class QrController extends HttpServlet {
  private static final String RUTA_LOGIN = "/login";

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    if (token(session) == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }

    String contenido = request.getParameter("contenido");
    if (!CodigoQrService.esContenidoValido(contenido)) {
      response.sendError(HttpServletResponse.SC_BAD_REQUEST, CodigoQrService.FORMATO_INVALIDO);
      return;
    }

    byte[] png = CodigoQrService.png(contenido);
    response.setContentType("image/png");
    response.setContentLength(png.length);
    // The image of a code never changes; private: only this browser may keep it
    response.setHeader("Cache-Control", "private, max-age=3600");
    response.getOutputStream().write(png);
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
