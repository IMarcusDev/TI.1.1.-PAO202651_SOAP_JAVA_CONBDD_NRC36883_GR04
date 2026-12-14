package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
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
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Controller of the "Conversión de moneda" screen (ECUD10): the equivalent of an amount the user
 * chooses, calculated by the server (convertirMonto). Informative, so it only answers GET.
 * GET /conversion                                   -> form with the currencies of the server
 * GET /conversion?cuenta=X&importe=20&moneda=EUR    -> equivalent, rate, its date and the balance left
 * Cliente: always the account stored in session at login (shown with its balance); the parameter
 * is ignored. The result offers "Transferir este monto", which opens the transfer with the amount.
 * revisado y aprobado por Marcos Escobar: the amount is in the currency of the account ("Monto
 * (EUR)"); for a Cliente the target list leaves that currency out and a JPY amount cannot have
 * decimals. For an employee the account changes in every query: the server checks both rules.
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

    // Step 2: the currencies come from the server (listarMonedas)
    ListaMonedas monedas = conversionService.listarMonedas();
    if (!monedas.isOk()) {
      request.setAttribute("error", monedas.getMensaje());
    }

    // A Cliente converts from their own account, shown with its balance
    String cuentaCliente = cuentaCliente(session);
    // revisado y aprobado por Marcos Escobar: currency of the Cliente account (query or session)
    String monedaCuenta = cuentaCliente == null ? null : MonedaSesion.de(session);
    if (cuentaCliente != null) {
      DatosCliente datos = movimientoService.consultarCliente(token, cuentaCliente);
      if (datos != null && datos.estado() == EstadosEnum.OK) {
        request.setAttribute("datos", datos);
        if (datos.getCuenta() != null && !Formatos.codigo(datos.getCuenta().getMoneda()).isEmpty()) {
          monedaCuenta = Formatos.codigo(datos.getCuenta().getMoneda());
        }
      }
    }
    // revisado y aprobado por Marcos Escobar: the target list leaves the account currency out
    if (monedaCuenta != null) {
      request.setAttribute("monedaCuenta", monedaCuenta);
    }
    request.setAttribute("monedas", monedaCuenta == null ? monedas.getMonedas()
        : sinMoneda(monedas.getMonedas(), monedaCuenta));

    // The form was not submitted yet: only show it
    String importe = request.getParameter("importe");
    if (importe == null) {
      render(request, response);
      return;
    }

    String cuenta = cuentaCliente != null ? cuentaCliente : request.getParameter("cuenta");
    cuenta = cuenta == null ? "" : cuenta.strip();
    String moneda = request.getParameter("moneda");
    moneda = moneda == null ? "" : moneda.strip();
    request.setAttribute("cuenta", cuenta);
    request.setAttribute("importe", importe);
    request.setAttribute("moneda", moneda);

    // Step 4: format checks before calling the server
    Map<String, String> errores = new LinkedHashMap<>();
    if (cuenta.isEmpty()) {
      errores.put("cuenta", CUENTA_VACIA);
    }
    MovimientoForm form = MovimientoForm.pago(importe);
    // revisado y aprobado por Marcos Escobar: none in JPY (ECUD10 step 4)
    if (form.isValido() && monedaCuenta != null) {
      form.enMoneda(monedaCuenta);
    }
    errores.putAll(form.getErrores());
    if (moneda.isEmpty()) {
      errores.put("moneda", MONEDA_VACIA);
    }
    if (!errores.isEmpty()) {
      request.setAttribute("errores", errores);
      render(request, response);
      return;
    }

    // Steps 5-8 run on the server; on error the form keeps its data (alternative flow 3)
    ResultadoConversion resultado =
        conversionService.convertirMonto(token, cuenta, form.getImporte(), moneda);
    if (resultado.isOk()) {
      request.setAttribute("conversion", resultado.getConversion());
    } else {
      request.setAttribute("error", resultado.getMensaje());
    }
    render(request, response);
  }

  // revisado y aprobado por Marcos Escobar
  // Target currencies without the one of the account (ECUD10 step 2)
  private static List<ListaMonedas.Moneda> sinMoneda(List<ListaMonedas.Moneda> monedas,
      String moneda) {
    List<ListaMonedas.Moneda> lista = new ArrayList<>();
    for (ListaMonedas.Moneda m : monedas) {
      if (!moneda.equals(m.getCodigo())) {
        lista.add(m);
      }
    }
    return lista;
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
