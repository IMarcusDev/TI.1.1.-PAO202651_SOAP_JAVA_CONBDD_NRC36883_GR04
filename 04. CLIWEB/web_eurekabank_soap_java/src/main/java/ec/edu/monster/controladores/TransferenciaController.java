package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.Cotizacion;
import ec.edu.monster.modelos.dto.Formatos;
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
import java.util.regex.Pattern;

/**
 * Controller of the transfer screen.
 * GET  /transferencia                 -> empty form, or the receipt after a successful transfer
 * POST /transferencia paso=revisar    -> validates and shows the confirmation
 * POST /transferencia paso=editar     -> back to the form keeping the values
 * POST /transferencia paso=confirmar  -> re-validates, calls the SOAP service and redirects (PRG)
 * Empleado: any source account; its key is asked on the confirmation step.
 * Cliente: the source is always the account stored in session at login, no key (sent as "").
 * The key is only read on confirm: it is never put in the request, the view or the session.
 * Accounts in different currencies (ECUD3, alternative flow 11; revisado y aprobado por Marcos
 * Escobar): the currency is the one of each account, the user does not choose it. Before the
 * confirmation the controller asks cotizarTransferencia, so the summary says, for example,
 * "¿Transferir 20.00 USD ...? Recibirá 17.25 EUR (tasa 0.8625 al 11/12/2026)"; the confirm step
 * calls registrarTransferencia, and the receipt shows the debited and credited amounts, the rate
 * and its date as the server applied them. A Cliente in JPY cannot type decimals.
 * GET /transferencia?importe=20.00 (and origen for an employee) pre-fills the form
 * ("Transferir este monto").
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

  // revisado y aprobado por Marcos Escobar: currency code sent back by the confirmation form
  private static final Pattern CODIGO_MONEDA = Pattern.compile("[A-Z]{3}");

  private final transient MovimientoService movimientoService;

  public TransferenciaController() {
    this(new MovimientoService());
  }

  // Used by the tests to inject a mock model
  TransferenciaController(MovimientoService movimientoService) {
    this.movimientoService = movimientoService;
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
    showForm(request, response, origen, null, request.getParameter("importe"));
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

    if ("editar".equals(paso)) {
      showForm(request, response, origen, destino, importe);
      return;
    }

    // Always validated, also on confirm: hidden fields can be tampered with
    MovimientoForm form = MovimientoForm.transferencia(origen, destino, importe);
    // revisado y aprobado por Marcos Escobar: a Cliente in JPY cannot type decimals; for an
    // employee the server checks it (and the quote answers the message)
    if (form.isValido() && esCliente) {
      form.enMoneda(MonedaSesion.de(session));
    }
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showForm(request, response, origen, destino, importe);
      return;
    }

    if (!"confirmar".equals(paso)) {
      showConfirmation(request, response, token, form);
      return;
    }

    String clave = "";
    if (!esCliente) {
      // Key of the source account, sent as typed (no trim)
      clave = request.getParameter("clave");
      if (clave == null || clave.isBlank()) {
        request.setAttribute("errores", Map.of("clave", CLAVE_VACIA));
        showConfirmation(request, response, token, form);
        return;
      }
    }

    // revisado y aprobado por Marcos Escobar: the server converts by itself when the accounts
    // have different currencies (registrarTransferenciaConversion no longer exists)
    MovimientoResponseDTO resultado = movimientoService.registrarTransferencia(
        token, form.getOrigen(), form.getDestino(), form.getImporte(), clave);

    if (resultado == null || resultado.getEstado() != EstadosEnum.OK) {
      request.setAttribute("error", resultado == null
          ? "No se pudo registrar la transferencia" : resultado.getMensaje());
      showForm(request, response, origen, destino, importe);
      return;
    }

    // Only Strings in the session (the generated DTO is not Serializable), never the key
    Map<String, String> comprobante = new LinkedHashMap<>();
    comprobante.put("operacion", "Transferencia");
    comprobante.put("origen", form.getOrigen());
    comprobante.put("destino", form.getDestino());
    // revisado y aprobado por Marcos Escobar: debited amount in the source currency and, with
    // conversion, the credited amount, the rate and its date the server really applied
    boolean conversion = Boolean.TRUE.equals(resultado.isConversion());
    String monedaOrigen = conversion && resultado.getMonedaOrigen() != null
        ? resultado.getMonedaOrigen() : monedaOrigen(request, form);
    comprobante.put("importe", MovimientoForm.formatearImporte(form.getImporte(), monedaOrigen));
    if (conversion) {
      comprobante.put("acreditado", Formatos.dinero(resultado.getImporteConvertido(),
          resultado.getMonedaDestino()));
      comprobante.put("tasa", Formatos.tasa(resultado.getTasa()) + " al "
          + Formatos.dia(resultado.getFechaTasa()));
    }
    comprobante.put("idMovimiento", String.valueOf(resultado.getNumeroMovimiento()));
    if (resultado.getNuevoSaldo() != null) {
      comprobante.put("nuevoSaldo",
          MovimientoForm.formatearImporte(resultado.getNuevoSaldo(), monedaOrigen));
    }
    comprobante.put("fecha", LocalDateTime.now().format(FECHA));
    comprobante.put("mensaje", resultado.getMensaje());
    session.setAttribute(FLASH, comprobante);

    // Post/Redirect/Get: a browser refresh never repeats the transfer
    response.sendRedirect(request.getContextPath() + RUTA);
  }

  // Confirmation state with the validated values (the key input is always rendered empty).
  // revisado y aprobado por Marcos Escobar: it first asks the server for the quote (validates
  // the data and, between currencies, the amount the destination receives); on error the form
  // keeps the data and shows the message (alternative flow 12)
  private void showConfirmation(HttpServletRequest request, HttpServletResponse response,
      String token, MovimientoForm form) throws ServletException, IOException {
    Cotizacion cotizacion = movimientoService.cotizarTransferencia(
        token, form.getOrigen(), form.getDestino(), form.getImporte());
    if (cotizacion == null || !cotizacion.isOk()) {
      request.setAttribute("error", cotizacion == null
          ? "No se pudo cotizar la transferencia" : cotizacion.getMensaje());
      showForm(request, response, form.getOrigen(), form.getDestino(),
          form.getImporte().toPlainString());
      return;
    }
    request.setAttribute("cotizacion", cotizacion);
    request.setAttribute("monedaOrigen", Formatos.codigo(cotizacion.getMonedaOrigen()));
    request.setAttribute("origen", form.getOrigen());
    request.setAttribute("destino", form.getDestino());
    request.setAttribute("importe", form.getImporte().toPlainString());
    request.setAttribute("importeFormateado",
        MovimientoForm.formatearImporte(form.getImporte(), cotizacion.getMonedaOrigen()));
    render(request, response, "confirmacion");
  }

  // Form state keeping what the user typed
  // revisado y aprobado por Marcos Escobar: the amount label shows the currency of the session
  private void showForm(HttpServletRequest request, HttpServletResponse response,
      String origen, String destino, String importe) throws ServletException, IOException {
    request.setAttribute("monedaCuenta", MonedaSesion.de(request.getSession(false)));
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
  // Currency of the source account for the receipt: the one the quote put in the confirmation
  // (only a well-formed code), else the one of the session; "" when it is not known
  private static String monedaOrigen(HttpServletRequest request, MovimientoForm form) {
    String valor = request.getParameter("monedaOrigen");
    String codigo = Formatos.codigo(valor);
    return CODIGO_MONEDA.matcher(codigo).matches() ? codigo : form.getMoneda();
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
