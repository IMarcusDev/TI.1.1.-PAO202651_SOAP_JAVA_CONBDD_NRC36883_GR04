package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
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
 * Controller of the "Establecimientos" screen (employee-only, AuthFilter): the merchants that
 * receive QR payments, each one with its QR image (/qr.png).
 * GET  /establecimientos -> registration form + list of merchants
 * POST /establecimientos -> validates, registers and redirects (PRG) with a one-time message
 * Server errors are shown as the server sends them.
 */
@WebServlet(name = "EstablecimientosController", urlPatterns = {"/establecimientos"})
public class EstablecimientosController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/establecimientos.jsp";
  private static final String RUTA = "/establecimientos";
  private static final String RUTA_LOGIN = "/login";
  // Session flash key: the success message survives exactly one redirect
  private static final String FLASH = "mensajeEstablecimiento";

  private final transient PagoQrService pagoQrService;

  public EstablecimientosController() {
    this(new PagoQrService());
  }

  // Used by the tests to inject a mock model
  EstablecimientosController(PagoQrService pagoQrService) {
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

    Object mensaje = session.getAttribute(FLASH);
    if (mensaje != null) {
      session.removeAttribute(FLASH);
      request.setAttribute("exito", mensaje);
    }
    listar(request, token);
    render(request, response);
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

    EstablecimientoForm form = new EstablecimientoForm(
        request.getParameter("nombre"), request.getParameter("ruc"), request.getParameter("direccion"),
        request.getParameter("telefono"), request.getParameter("correo"),
        request.getParameter("cuentaReceptora"));
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showForm(request, response, token, form);
      return;
    }

    RegistroEstablecimiento resultado = pagoQrService.registrarEstablecimiento(token, form.getNombre(),
        form.getRuc(), form.getDireccion(), form.getTelefono(), form.getCorreo(), form.getCuentaReceptora());
    if (resultado == null || resultado.estado() != EstadosEnum.OK) {
      request.setAttribute("error", resultado == null
          ? "No se pudo registrar el establecimiento" : resultado.mensaje());
      showForm(request, response, token, form);
      return;
    }

    session.setAttribute(FLASH, resultado.mensaje());
    // Post/Redirect/Get: a browser refresh never registers the merchant twice
    response.sendRedirect(request.getContextPath() + RUTA);
  }

  // Form again with the typed values, plus the list below it
  private void showForm(HttpServletRequest request, HttpServletResponse response, String token,
      EstablecimientoForm form) throws ServletException, IOException {
    request.setAttribute("valores", form.getValores());
    listar(request, token);
    render(request, response);
  }

  private void listar(HttpServletRequest request, String token) {
    ListaEstablecimientos lista = pagoQrService.listarEstablecimientos(token);
    if (lista == null || lista.estado() != EstadosEnum.OK) {
      // A previous registration error has priority over the list error
      if (request.getAttribute("error") == null) {
        request.setAttribute("error", lista == null
            ? "No se pudieron consultar los establecimientos" : lista.mensaje());
      }
    } else {
      request.setAttribute("lista", lista);
    }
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
