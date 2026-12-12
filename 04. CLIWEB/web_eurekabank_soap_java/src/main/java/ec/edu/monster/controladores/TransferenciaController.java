package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import ec.edu.monster.modelos.servicios.ConversionService;
import ec.edu.monster.modelos.servicios.MovimientoService;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import ec.edu.monster.ws.movimiento.MovimientoResponseDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller of the transfer screen.
 * GET  /transferencia                 -> empty form, or the receipt after a successful transfer
 * POST /transferencia paso=revisar    -> validates and shows the confirmation
 * POST /transferencia paso=editar     -> back to the form keeping the values
 * POST /transferencia paso=confirmar  -> re-validates, calls the SOAP service and redirects (PRG)
 * Empleado: any source account; its key is asked on the confirmation step.
 * Cliente: the source is always the account stored in session at login, no key (sent as "").
 * The key is only read on confirm: it is never put in the request, the view or the session.
 * Optional "Moneda de recepción" (ECUD3, alternative flow 11; revisado y aprobado por Marcos
 * Escobar): the confirmation shows the approximate equivalent (convertirMonto) and the confirm
 * step calls registrarTransferenciaConversion; the receipt shows the equivalent, rate and date.
 * GET /transferencia?importe=20.00&moneda=EUR pre-fills the form ("Transferir este monto").
 */
@WebServlet(name = "TransferenciaController", urlPatterns = {"/transferencia"})
public class TransferenciaController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/transferencia.jsp";
  private static final String RUTA = "/transferencia";
  private static final String RUTA_LOGIN = "/login";
  // Session flash key: the receipt survives exactly one redirect
  private static final String FLASH = "comprobanteTransferencia";
  private static final String CLAVE_VACIA = "Ingrese la clave de la cuenta";
  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

  private final transient MovimientoService movimientoService;
  private final transient ConversionService conversionService;

  public TransferenciaController() {
    this(new MovimientoService(), new ConversionService());
  }

  // Used by the tests to inject a mock model
  TransferenciaController(MovimientoService movimientoService) {
    this(movimientoService, new ConversionService());
  }

  // revisado y aprobado por Marcos Escobar: used by the tests to inject both mock models
  TransferenciaController(MovimientoService movimientoService, ConversionService conversionService) {
    this.movimientoService = movimientoService;
    this.conversionService = conversionService;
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

    Object comprobante = session.getAttribute(FLASH);
    if (comprobante != null) {
      session.removeAttribute(FLASH);
      request.setAttribute("comprobante", comprobante);
      render(request, response, "comprobante");
      return;
    }
    String cuentaCliente = cuentaCliente(session);
    // revisado y aprobado por Marcos Escobar: "Transferir este monto" from the conversion screen
    String origen = cuentaCliente != null ? cuentaCliente : request.getParameter("origen");
    showForm(request, response, origen, null, request.getParameter("importe"),
        moneda(request.getParameter("moneda")));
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

    // A Cliente can only transfer from their own account: the form value is ignored
    String cuentaCliente = cuentaCliente(session);
    boolean esCliente = cuentaCliente != null;

    String paso = request.getParameter("paso");
    String origen = esCliente ? cuentaCliente : request.getParameter("origen");
    String destino = request.getParameter("destino");
    String importe = request.getParameter("importe");
    String moneda = moneda(request.getParameter("moneda"));

    if ("editar".equals(paso)) {
      showForm(request, response, origen, destino, importe, moneda);
      return;
    }

    // Always validated, also on confirm: hidden fields can be tampered with
    MovimientoForm form = MovimientoForm.transferencia(origen, destino, importe);
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showForm(request, response, origen, destino, importe, moneda);
      return;
    }

    if (!"confirmar".equals(paso)) {
      showConfirmation(request, response, token, form, moneda);
      return;
    }

    String clave = "";
    if (!esCliente) {
      // Key of the source account, sent as typed (no trim)
      clave = request.getParameter("clave");
      if (clave == null || clave.isBlank()) {
        request.setAttribute("errores", Map.of("clave", CLAVE_VACIA));
        showConfirmation(request, response, token, form, moneda);
        return;
      }
    }

    // revisado y aprobado por Marcos Escobar: with a receiving currency the server converts too
    MovimientoResponseDTO resultado = moneda.isEmpty()
        ? movimientoService.registrarTransferencia(
            token, form.getOrigen(), form.getDestino(), form.getImporte(), clave)
        : movimientoService.registrarTransferenciaConversion(
            token, form.getOrigen(), form.getDestino(), form.getImporte(), clave, moneda);

    if (resultado == null || resultado.getEstado() != EstadosEnum.OK) {
      request.setAttribute("error", resultado == null
          ? "No se pudo registrar la transferencia" : resultado.getMensaje());
      showForm(request, response, origen, destino, importe, moneda);
      return;
    }

    // Only Strings in the session (the generated DTO is not Serializable), never the key
    Map<String, String> comprobante = new LinkedHashMap<>();
    comprobante.put("operacion", "Transferencia");
    comprobante.put("origen", form.getOrigen());
    comprobante.put("destino", form.getDestino());
    comprobante.put("importe", form.getImporteFormateado());
    comprobante.put("idMovimiento", String.valueOf(resultado.getNumeroMovimiento()));
    if (resultado.getNuevoSaldo() != null) {
      comprobante.put("nuevoSaldo", MovimientoForm.formatearImporte(resultado.getNuevoSaldo()));
    }
    // revisado y aprobado por Marcos Escobar: "Enviado: 20.00 USD. Equivalente: 18.48 EUR (...)"
    String equivalente = Formatos.equivalente(resultado.getImporteConvertido(),
        resultado.getMonedaDestino(), resultado.getTasa(), resultado.getFechaTasa());
    if (!equivalente.isEmpty()) {
      comprobante.put("enviado", Formatos.monto(form.getImporte()) + " USD");
      comprobante.put("equivalente", equivalente);
    }
    comprobante.put("fecha", LocalDateTime.now().format(FECHA));
    comprobante.put("mensaje", resultado.getMensaje());
    session.setAttribute(FLASH, comprobante);

    // Post/Redirect/Get: a browser refresh never repeats the transfer
    response.sendRedirect(request.getContextPath() + RUTA);
  }

  // Confirmation state with the validated values (the key input is always rendered empty).
  // revisado y aprobado por Marcos Escobar: with a receiving currency it first asks the server
  // for the approximate equivalent; if it cannot be calculated the form shows the message
  private void showConfirmation(HttpServletRequest request, HttpServletResponse response,
      String token, MovimientoForm form, String moneda) throws ServletException, IOException {
    if (!moneda.isEmpty()) {
      ResultadoConversion conversion = conversionService.convertirMonto(
          token, form.getOrigen(), form.getImporte(), moneda);
      if (!conversion.isOk()) {
        request.setAttribute("error", conversion.getMensaje());
        showForm(request, response, form.getOrigen(), form.getDestino(),
            form.getImporte().toPlainString(), moneda);
        return;
      }
      request.setAttribute("conversion", conversion.getConversion());
    }
    request.setAttribute("moneda", moneda);
    request.setAttribute("origen", form.getOrigen());
    request.setAttribute("destino", form.getDestino());
    request.setAttribute("importe", form.getImporte().toPlainString());
    request.setAttribute("importeFormateado", form.getImporteFormateado());
    render(request, response, "confirmacion");
  }

  // Form state keeping what the user typed; the currencies come from the server
  // (revisado y aprobado por Marcos Escobar: without them the selector only offers USD)
  private void showForm(HttpServletRequest request, HttpServletResponse response,
      String origen, String destino, String importe, String moneda)
      throws ServletException, IOException {
    request.setAttribute("monedas", conversionService.listarMonedas().getMonedas());
    request.setAttribute("moneda", moneda);
    request.setAttribute("origen", origen);
    request.setAttribute("destino", destino);
    request.setAttribute("importe", importe);
    render(request, response, "formulario");
  }

  private void render(HttpServletRequest request, HttpServletResponse response, String vista)
      throws ServletException, IOException {
    request.setAttribute("vista", vista);
    request.getRequestDispatcher(VISTA).forward(request, response);
  }

  // revisado y aprobado por Marcos Escobar
  // Receiving currency: "" (or USD) means a plain transfer in dollars
  private static String moneda(String valor) {
    String moneda = valor == null ? "" : valor.strip().toUpperCase(java.util.Locale.ROOT);
    return "USD".equals(moneda) ? "" : moneda;
  }

  // Session token, or null when there is no logged-in user
  private static String token(HttpSession session) {
    if (session == null) {
      return null;
    }
    Object token = session.getAttribute("token");
    return token instanceof String value && !value.isBlank() ? value : null;
  }

  // Account stored at login for a Cliente, or null for an employee
  private static String cuentaCliente(HttpSession session) {
    Object cuenta = session.getAttribute("cuenta");
    return cuenta instanceof String value && !value.isBlank() ? value : null;
  }
}
