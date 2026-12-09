package ec.edu.monster.filtros;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;

/**
 * Access control for every protected screen, applied BEFORE the controller runs.
 * 1. No logged-in user (no session or blank token) -> /login
 * 2. Employee-only screen (/deposito, /establecimientos, /qr.png, /anular-pago, /admin-agencias,
 *    /admin-agencias/estado) and the user is not "Empleado" -> /menu
 * 3. Cliente-only screen (/pago-qr: pays from the session account) and the user is not
 *    "Cliente" -> /menu
 *
 * A Cliente reaches /retiro, /transferencia, /movimientos, /cuenta, /conversion, /comprobante and
 * /historial-pagos: those controllers always use the account stored in session at login, never
 * one taken from the form (the server also checks the ownership of a receipt).
 *
 * The agencies map (/agencias) and its data (/api/agencias) are public (no login), so they are
 * deliberately NOT in urlPatterns; never add a wildcard pattern that would catch them.
 */
@WebFilter(filterName = "AuthFilter",
    urlPatterns = {"/menu", "/retiro", "/transferencia", "/deposito", "/movimientos", "/cuenta", "/conversion",
        "/establecimientos", "/qr.png", "/pago-qr", "/comprobante", "/historial-pagos", "/anular-pago",
        "/admin-agencias", "/admin-agencias/estado"})
public class AuthFilter extends HttpFilter {
  // Must match the user type names returned by the server (USUARIO_TIPOS)
  public static final String ROL_EMPLEADO = "Empleado";
  public static final String ROL_CLIENTE = "Cliente";

  // Screens only an employee (bank teller) can use
  private static final Set<String> SOLO_EMPLEADO =
      Set.of("/deposito", "/establecimientos", "/qr.png", "/anular-pago", "/admin-agencias",
          "/admin-agencias/estado");

  // Screens only a Cliente can use (an employee has no account of their own to pay from)
  private static final Set<String> SOLO_CLIENTE = Set.of("/pago-qr");

  private static final String RUTA_LOGIN = "/login";
  private static final String RUTA_MENU = "/menu";

  @Override
  protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    // getSession(false): never create a session just to check the login
    HttpSession session = request.getSession(false);

    if (!hasToken(session)) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }

    String path = request.getServletPath();
    Object tipoUsuario = session.getAttribute("tipoUsuario");
    boolean soloEmpleado = SOLO_EMPLEADO.contains(path) && !ROL_EMPLEADO.equals(tipoUsuario);
    boolean soloCliente = SOLO_CLIENTE.contains(path) && !ROL_CLIENTE.equals(tipoUsuario);
    if (soloEmpleado || soloCliente) {
      response.sendRedirect(request.getContextPath() + RUTA_MENU);
      return;
    }

    // Allowed: continue to the controller
    chain.doFilter(request, response);
  }

  private static boolean hasToken(HttpSession session) {
    if (session == null) {
      return false;
    }
    Object token = session.getAttribute("token");
    return token instanceof String value && !value.isBlank();
  }
}
