package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.modelos.servicios.CodigoQrService;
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
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Controller of the "Pagar con QR" screen (Cliente-only, AuthFilter).
 * GET  /pago-qr                -> camera scanner + manual entry (vista = escaner)
 * GET  /pago-qr?contenido=QR   -> merchant name, RUC and address + amount form (vista = confirmacion);
 *                                 the merchant is always shown before confirming
 * POST /pago-qr                -> validates the amount, pays and redirects to /comprobante (PRG)
 * The idempotency key is a UUID created here when the confirmation is rendered (hidden field):
 * a resubmitted form sends the same key and the server returns the original payment.
 * The source account is the one in session; the server takes it from the token.
 */
@WebServlet(name = "PagoQrController", urlPatterns = {"/pago-qr"})
public class PagoQrController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/pago-qr.jsp";
  private static final String RUTA_LOGIN = "/login";
  private static final String RUTA_COMPROBANTE = "/comprobante?referencia=";
  // Session flash key read by ComprobanteController
  static final String FLASH = "comprobantePago";
  private static final String CONTENIDO_VACIO = "Ingrese el contenido del código QR";
  private static final String SOLICITUD_INVALIDA =
      "La solicitud de pago no es válida, escanee el código nuevamente";
  private static final Pattern UUID_TEXTO =
      Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

  private final transient PagoQrService pagoQrService;

  public PagoQrController() {
    this(new PagoQrService());
  }

  // Used by the tests to inject a mock model
  PagoQrController(PagoQrService pagoQrService) {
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
    request.setAttribute("cuenta", cuentaCliente(session));

    String contenido = request.getParameter("contenido");
    if (contenido == null) {
      render(request, response, "escaner");
      return;
    }

    contenido = contenido.strip();
    if (contenido.isEmpty()) {
      request.setAttribute("errores", Map.of("contenido", CONTENIDO_VACIO));
      render(request, response, "escaner");
      return;
    }
    // Checked here too: a wrong format never reaches the server
    if (!CodigoQrService.esContenidoValido(contenido)) {
      request.setAttribute("contenido", contenido);
      request.setAttribute("errores", Map.of("contenido", CodigoQrService.FORMATO_INVALIDO));
      render(request, response, "escaner");
      return;
    }

    // A fresh key per confirmation: a new payment is never mistaken for a repeated one
    showConfirmation(request, response, token, contenido, UUID.randomUUID().toString(), null);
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
    request.setAttribute("cuenta", cuentaCliente(session));

    String contenido = strip(request.getParameter("contenido"));
    String clave = strip(request.getParameter("claveIdempotencia"));
    String importe = request.getParameter("importe");

    // Hidden fields can be tampered with: start again from the scanner
    if (!CodigoQrService.esContenidoValido(contenido) || !UUID_TEXTO.matcher(clave).matches()) {
      request.setAttribute("error", SOLICITUD_INVALIDA);
      render(request, response, "escaner");
      return;
    }

    request.setAttribute("importe", importe);
    MovimientoForm form = MovimientoForm.pago(importe);
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showConfirmation(request, response, token, contenido, clave, null);
      return;
    }

    ResultadoPago resultado = pagoQrService.pagarQr(token, contenido, form.getImporte(), clave);
    if (resultado == null || resultado.estado() != EstadosEnum.OK || resultado.getPago() == null) {
      // Same key on purpose: if the payment did go through, retrying will not pay twice
      showConfirmation(request, response, token, contenido, clave, resultado == null
          ? "No se pudo registrar el pago" : resultado.mensaje());
      return;
    }

    String referencia = resultado.getPago().getReferencia();
    // Only Strings in the session; the new balance only comes in this answer
    Map<String, String> comprobante = new LinkedHashMap<>();
    comprobante.put("referencia", referencia);
    comprobante.put("mensaje", resultado.mensaje());
    comprobante.put("nuevoSaldo", resultado.getPago().getNuevoSaldoFormateado());
    session.setAttribute(FLASH, comprobante);

    // Post/Redirect/Get: a browser refresh shows the receipt, it never pays again
    response.sendRedirect(request.getContextPath() + RUTA_COMPROBANTE
        + URLEncoder.encode(referencia, StandardCharsets.UTF_8));
  }

  /**
   * Confirmation with the merchant data taken from the server (never from the form).
   * When the code is no longer valid, back to the scanner with the error.
   */
  private void showConfirmation(HttpServletRequest request, HttpServletResponse response,
      String token, String contenido, String clave, String error)
      throws ServletException, IOException {
    ConsultaQr consulta = pagoQrService.consultarQr(token, contenido);
    if (consulta == null || consulta.estado() != EstadosEnum.OK || consulta.getComercio() == null) {
      request.setAttribute("contenido", contenido);
      request.setAttribute("error", error != null ? error
          : consulta == null ? "No se pudo consultar el código QR" : consulta.mensaje());
      render(request, response, "escaner");
      return;
    }
    if (error != null) {
      request.setAttribute("error", error);
    }
    request.setAttribute("comercio", consulta.getComercio());
    request.setAttribute("contenido", contenido);
    request.setAttribute("claveIdempotencia", clave);
    render(request, response, "confirmacion");
  }

  private static void render(HttpServletRequest request, HttpServletResponse response, String vista)
      throws ServletException, IOException {
    request.setAttribute("vista", vista);
    request.getRequestDispatcher(VISTA).forward(request, response);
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

  // Account stored at login for a Cliente (the source account of the payment)
  private static String cuentaCliente(HttpSession session) {
    Object cuenta = session.getAttribute("cuenta");
    return cuenta instanceof String value && !value.isBlank() ? value : null;
  }
}
