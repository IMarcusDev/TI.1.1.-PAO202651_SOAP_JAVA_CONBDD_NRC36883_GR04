package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.modelos.dto.SolicitudesPagoQr;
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
import java.util.regex.Pattern;

/**
 * Controller of the "Pagar con QR" screen (Cliente-only, AuthFilter).
 * GET  /pago-qr                -> camera scanner + manual entry with a new payment request
 *                                 (vista = escaner, hidden field solicitud)
 * GET  /pago-qr?contenido=QR&solicitud=S
 *                              -> open S: merchant name, RUC and address + amount form
 *                                 (vista = confirmacion); the merchant is always shown before confirming
 *                              -> closed S (already paid): link to its receipt (vista = pagado)
 * POST /pago-qr                -> validates S, its key and the amount, pays, closes S and
 *                                 redirects to /comprobante (PRG)
 * Each scan opens one request bound in the session to one server-generated idempotency key
 * (SolicitudesPagoQr): a resubmitted form or a retry after an error sends the same key and the
 * server returns the original payment, and going Back after paying shows the closed request
 * instead of a form with a new key. Paying again needs a new scan.
 * The source account is the one in session; the server takes it from the token.
 * revisado y aprobado por Marcos Escobar: when the account of the session is not in USD only the
 * message «El pago con QR solo está disponible para cuentas en USD» is shown (vista = noDisponible).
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
  private static final String SOLICITUD_EXPIRADA =
      "La solicitud de pago no es válida o expiró, escanee el código nuevamente";
  // Session attribute holding the payment requests of the Cliente
  static final String SOLICITUDES = "solicitudesPagoQr";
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
    // revisado y aprobado por Marcos Escobar: only USD accounts pay with QR (the server checks too)
    if (MonedaSesion.bloqueaPagoQr(session)) {
      request.setAttribute("error", MonedaSesion.QR_SOLO_USD);
      render(request, response, "noDisponible");
      return;
    }

    SolicitudesPagoQr solicitudes = solicitudes(session);
    String contenido = request.getParameter("contenido");
    if (contenido == null) {
      // A new scan always opens a new payment request
      showScanner(request, response, solicitudes.abrir(), null);
      return;
    }

    String solicitud = strip(request.getParameter("solicitud"));
    // Back after paying: the request is closed, its receipt is shown instead of a new form
    String referencia = solicitudes.referencia(solicitud);
    if (referencia != null) {
      request.setAttribute("referencia", referencia);
      render(request, response, "pagado");
      return;
    }
    if (!solicitudes.estaAbierta(solicitud)) {
      showScanner(request, response, solicitudes.abrir(), SOLICITUD_EXPIRADA);
      return;
    }

    contenido = contenido.strip();
    if (contenido.isEmpty()) {
      request.setAttribute("errores", Map.of("contenido", CONTENIDO_VACIO));
      showScanner(request, response, solicitud, null);
      return;
    }
    // Checked here too: a wrong format never reaches the server
    if (!CodigoQrService.esContenidoValido(contenido)) {
      request.setAttribute("contenido", contenido);
      request.setAttribute("errores", Map.of("contenido", CodigoQrService.FORMATO_INVALIDO));
      showScanner(request, response, solicitud, null);
      return;
    }

    // The key bound to this request: every GET of the same scan renders the same key
    showConfirmation(request, response, token, contenido, solicitud, solicitudes.clave(solicitud),
        null);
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
    // revisado y aprobado por Marcos Escobar: only USD accounts pay with QR (the server checks too)
    if (MonedaSesion.bloqueaPagoQr(session)) {
      request.setAttribute("error", MonedaSesion.QR_SOLO_USD);
      render(request, response, "noDisponible");
      return;
    }

    SolicitudesPagoQr solicitudes = solicitudes(session);
    String solicitud = strip(request.getParameter("solicitud"));
    String contenido = strip(request.getParameter("contenido"));
    String clave = strip(request.getParameter("claveIdempotencia"));
    String importe = request.getParameter("importe");

    // Hidden fields can be tampered with: start again from the scanner
    if (!CodigoQrService.esContenidoValido(contenido) || !UUID_TEXTO.matcher(clave).matches()) {
      showScanner(request, response, solicitudes.abrir(), SOLICITUD_INVALIDA);
      return;
    }
    // Only the key the server bound to an open request: a closed (paid) request never pays again
    if (!solicitudes.aceptaClave(solicitud, clave)) {
      showScanner(request, response, solicitudes.abrir(), SOLICITUD_EXPIRADA);
      return;
    }

    request.setAttribute("importe", importe);
    MovimientoForm form = MovimientoForm.pago(importe);
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showConfirmation(request, response, token, contenido, solicitud, clave, null);
      return;
    }

    ResultadoPago resultado = pagoQrService.pagarQr(token, contenido, form.getImporte(), clave);
    if (resultado == null || resultado.estado() != EstadosEnum.OK || resultado.getPago() == null) {
      // The request stays open with the same key: if the payment did go through, retrying will
      // not pay twice
      showConfirmation(request, response, token, contenido, solicitud, clave, resultado == null
          ? "No se pudo registrar el pago" : resultado.mensaje());
      return;
    }

    String referencia = resultado.getPago().getReferencia();
    solicitudes.cerrar(solicitud, referencia);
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
      String token, String contenido, String solicitud, String clave, String error)
      throws ServletException, IOException {
    ConsultaQr consulta = pagoQrService.consultarQr(token, contenido);
    if (consulta == null || consulta.estado() != EstadosEnum.OK || consulta.getComercio() == null) {
      request.setAttribute("contenido", contenido);
      showScanner(request, response, solicitud, error != null ? error
          : consulta == null ? "No se pudo consultar el código QR" : consulta.mensaje());
      return;
    }
    if (error != null) {
      request.setAttribute("error", error);
    }
    request.setAttribute("comercio", consulta.getComercio());
    request.setAttribute("contenido", contenido);
    request.setAttribute("solicitud", solicitud);
    request.setAttribute("claveIdempotencia", clave);
    render(request, response, "confirmacion");
  }

  // Scanner + manual entry; the form carries the payment request it belongs to
  private static void showScanner(HttpServletRequest request, HttpServletResponse response,
      String solicitud, String error) throws ServletException, IOException {
    if (error != null) {
      request.setAttribute("error", error);
    }
    request.setAttribute("solicitud", solicitud);
    render(request, response, "escaner");
  }

  // Payment requests of this session, created once (Strings only, bounded, thread-safe)
  private static SolicitudesPagoQr solicitudes(HttpSession session) {
    synchronized (session) {
      Object guardadas = session.getAttribute(SOLICITUDES);
      if (guardadas instanceof SolicitudesPagoQr solicitudes) {
        return solicitudes;
      }
      SolicitudesPagoQr solicitudes = new SolicitudesPagoQr();
      session.setAttribute(SOLICITUDES, solicitudes);
      return solicitudes;
    }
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
