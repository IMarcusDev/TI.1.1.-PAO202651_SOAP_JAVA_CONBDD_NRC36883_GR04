package ec.edu.monster.controladores;

import ec.edu.monster.integration.TasaCambioException;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.servicios.ConversionService;
import ec.edu.monster.modelos.servicios.MovimientoService;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller of the "Conversión de saldo" screen: the Mashup of the bank's own data
 * (balance from the SOAP server) with an external REST API (exchange rates).
 * Read-only and informative, so it only answers GET and never changes a balance.
 * GET /conversion                      -> form with the offered currencies
 * GET /conversion?cuenta=X&moneda=EUR  -> balance of X converted to EUR
 * Cliente: always the account stored in session at login; the parameter is ignored.
 */
@WebServlet(name = "ConversionController", urlPatterns = {"/conversion"})
public class ConversionController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/conversion.jsp";
  private static final String RUTA_LOGIN = "/login";
  private static final String CUENTA_VACIA = "Ingrese el número de cuenta";
  private static final String MONEDA_VACIA = "Seleccione la moneda de destino";

  private final transient MovimientoService movimientoService;
  private final transient ConversionService conversionService;

  public ConversionController() {
    this(new MovimientoService(), new ConversionService());
  }

  // Used by the tests to inject mock models
  ConversionController(MovimientoService movimientoService, ConversionService conversionService) {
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
    request.setAttribute("monedas", conversionService.getMonedas());
    request.setAttribute("etiquetasMonedas", conversionService.getEtiquetasMonedas());

    // The form was not submitted yet: only show it
    String moneda = request.getParameter("moneda");
    if (moneda == null) {
      render(request, response);
      return;
    }

    // A Cliente can only convert their own balance: the parameter is ignored
    String cuentaCliente = cuentaCliente(session);
    String cuenta = cuentaCliente != null ? cuentaCliente : request.getParameter("cuenta");
    cuenta = cuenta == null ? "" : cuenta.strip();
    moneda = moneda.strip();
    request.setAttribute("cuenta", cuenta);
    request.setAttribute("moneda", moneda);

    Map<String, String> errores = new LinkedHashMap<>();
    if (cuenta.isEmpty()) {
      errores.put("cuenta", CUENTA_VACIA);
    }
    if (moneda.isEmpty()) {
      errores.put("moneda", MONEDA_VACIA);
    }
    if (!errores.isEmpty()) {
      request.setAttribute("errores", errores);
      render(request, response);
      return;
    }

    // 1. Own data: the balance comes from the SOAP server
    DatosCliente datos = movimientoService.consultarCliente(token, cuenta);
    if (datos == null || datos.estado() != EstadosEnum.OK) {
      request.setAttribute("error", datos == null
          ? "No se pudo consultar el saldo de la cuenta" : datos.mensaje());
      render(request, response);
      return;
    }
    request.setAttribute("datos", datos);

    // 2. External data: the rate comes from the exchange rates API
    try {
      Conversion conversion = conversionService.convertir(datos.cuenta().saldo(), moneda);
      request.setAttribute("conversion", conversion);
    } catch (TasaCambioException | IllegalArgumentException e) {
      request.setAttribute("error", e.getMessage());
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

  // Account stored at login for a Cliente, or null for an employee
  private static String cuentaCliente(HttpSession session) {
    Object cuenta = session.getAttribute("cuenta");
    return cuenta instanceof String value && !value.isBlank() ? value : null;
  }
}
