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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * POST /anular-pago (employee-only, AuthFilter; CSRF checked by CsrfFilter): reverses a QR
 * payment with a required reason. The server returns the money to the client, debits the
 * merchant and audits who and when, only once per payment.
 * Always redirects back to /historial-pagos (PRG) with the result as a one-time flash message
 * (tipo = exito | error, mensaje, referencia). GET only goes back to the history.
 */
@WebServlet(name = "AnularPagoController", urlPatterns = {"/anular-pago"})
public class AnularPagoController extends HttpServlet {
  private static final String RUTA_LOGIN = "/login";
  private static final String RUTA_HISTORIAL = "/historial-pagos";
  // Session flash key read by HistorialPagosController
  static final String FLASH = "resultadoAnulacion";
  private static final int MAX_MOTIVO = 200;
  private static final String REFERENCIA_VACIA = "Indique la referencia del pago";
  private static final String MOTIVO_VACIO = "Ingrese el motivo de la anulación";
  private static final String MOTIVO_LARGO = "El motivo debe tener como máximo 200 caracteres";

  private final transient PagoQrService pagoQrService;

  public AnularPagoController() {
    this(new PagoQrService());
  }

  // Used by the tests to inject a mock model
  AnularPagoController(PagoQrService pagoQrService) {
    this.pagoQrService = pagoQrService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    response.sendRedirect(request.getContextPath() + RUTA_HISTORIAL);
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

    String referencia = strip(request.getParameter("referencia"));
    String motivo = strip(request.getParameter("motivo"));
    String cuenta = strip(request.getParameter("cuenta"));

    String error = referencia.isEmpty() ? REFERENCIA_VACIA
        : motivo.isEmpty() ? MOTIVO_VACIO
        : motivo.length() > MAX_MOTIVO ? MOTIVO_LARGO
        : null;
    if (error != null) {
      flash(session, "error", error, referencia);
    } else {
      ResultadoPago resultado = pagoQrService.anularPago(token, referencia, motivo);
      if (resultado == null || resultado.estado() != EstadosEnum.OK) {
        flash(session, "error", resultado == null ? "No se pudo anular el pago" : resultado.mensaje(),
            referencia);
      } else {
        flash(session, "exito", resultado.mensaje(), referencia);
      }
    }

    // Back to the same account the employee was looking at
    String destino = cuenta.isEmpty() ? RUTA_HISTORIAL
        : RUTA_HISTORIAL + "?cuenta=" + URLEncoder.encode(cuenta, StandardCharsets.UTF_8);
    response.sendRedirect(request.getContextPath() + destino);
  }

  // Only Strings in the session
  private static void flash(HttpSession session, String tipo, String mensaje, String referencia) {
    Map<String, String> resultado = new LinkedHashMap<>();
    resultado.put("tipo", tipo);
    resultado.put("mensaje", mensaje);
    resultado.put("referencia", referencia);
    session.setAttribute(FLASH, resultado);
  }

  private static String strip(String valor) {
    return valor == null ? "" : valor.strip();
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
