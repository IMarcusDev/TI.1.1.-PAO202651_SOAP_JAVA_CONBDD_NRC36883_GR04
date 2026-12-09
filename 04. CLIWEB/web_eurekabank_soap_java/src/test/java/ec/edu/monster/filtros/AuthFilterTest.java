package ec.edu.monster.filtros;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * AuthFilter runs before the protected controllers:
 * no login -> /login, a Cliente on an employee-only screen (/deposito) -> /menu.
 * A Cliente reaches /retiro, /transferencia, /movimientos, /cuenta and /conversion (limited to their own account by the controllers).
 * QR payments: /establecimientos, /qr.png and /anular-pago are employee-only; /pago-qr is
 * Cliente-only (an employee goes to /menu); /comprobante and /historial-pagos are for both.
 * Agencies: /admin-agencias and /admin-agencias/estado are employee-only; the map (/agencias)
 * and its data (/api/agencias) are public, so the filter is not mapped to them.
 */
class AuthFilterTest {
  private static final String CTX = "/web_eurekabank_soap_java";

  private final AuthFilter filter = new AuthFilter();
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final FilterChain chain = mock(FilterChain.class);
  private final HttpSession session = mock(HttpSession.class);

  // Simulates the request: path, and the session of a logged-in user (or none)
  private void givenRequest(String path, String token, String tipoUsuario) {
    when(request.getServletPath()).thenReturn(path);
    when(request.getContextPath()).thenReturn(CTX);
    if (token == null) {
      when(request.getSession(false)).thenReturn(null);
    } else {
      when(request.getSession(false)).thenReturn(session);
      when(session.getAttribute("token")).thenReturn(token);
      when(session.getAttribute("tipoUsuario")).thenReturn(tipoUsuario);
    }
  }

  private void assertBlockedTo(String route) throws Exception {
    verify(response).sendRedirect(CTX + route);
    verify(chain, never()).doFilter(any(ServletRequest.class), any(ServletResponse.class));
  }

  private void assertPassesThrough() throws Exception {
    verify(chain).doFilter(request, response);
    verify(response, never()).sendRedirect(anyString());
  }

  // The filter only runs on the paths it is mapped to
  @ParameterizedTest
  @ValueSource(strings = {"/menu", "/retiro", "/transferencia", "/deposito", "/movimientos", "/cuenta", "/conversion",
      "/establecimientos", "/qr.png", "/pago-qr", "/comprobante", "/historial-pagos", "/anular-pago",
      "/admin-agencias", "/admin-agencias/estado"})
  void protectedPathIsMapped(String path) {
    List<String> patterns = List.of(AuthFilter.class.getAnnotation(WebFilter.class).urlPatterns());
    assertTrue(patterns.contains(path), patterns.toString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"/menu", "/retiro", "/transferencia", "/deposito", "/movimientos", "/cuenta", "/conversion",
      "/establecimientos", "/qr.png", "/pago-qr", "/comprobante", "/historial-pagos", "/anular-pago",
      "/admin-agencias", "/admin-agencias/estado"})
  void withoutSessionGoesToLogin(String path) throws Exception {
    givenRequest(path, null, null);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/login");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/menu", "/retiro", "/transferencia", "/deposito", "/movimientos", "/cuenta", "/conversion",
      "/establecimientos", "/qr.png", "/pago-qr", "/comprobante", "/historial-pagos", "/anular-pago",
      "/admin-agencias", "/admin-agencias/estado"})
  void blankTokenGoesToLogin(String path) throws Exception {
    givenRequest(path, " ", "Empleado");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/login");
  }

  @Test
  void clienteCannotOpenDeposito() throws Exception {
    givenRequest("/deposito", "token", "Cliente");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @Test
  void sessionWithoutRoleCannotOpenDeposito() throws Exception {
    givenRequest("/deposito", "token", null);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/retiro", "/transferencia", "/movimientos", "/cuenta", "/conversion"})
  void clienteOpensOwnAccountOperations(String path) throws Exception {
    givenRequest(path, "token", "Cliente");
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  @Test
  void sessionWithoutTokenGoesToLogin() throws Exception {
    givenRequest("/retiro", "token", "Empleado");
    when(session.getAttribute("token")).thenReturn(null);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/login");
  }

  // The role name must match the server value exactly
  @ParameterizedTest
  @ValueSource(strings = {"empleado", "EMPLEADO", " Empleado"})
  void roleMustMatchExactly(String tipoUsuario) throws Exception {
    givenRequest("/deposito", "token", tipoUsuario);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"Cliente", "Empleado"})
  void anyLoggedUserOpensMenu(String tipoUsuario) throws Exception {
    givenRequest("/menu", "token", tipoUsuario);
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/retiro", "/transferencia", "/deposito", "/movimientos", "/cuenta", "/conversion"})
  void empleadoOpensEmployeeScreens(String path) throws Exception {
    givenRequest(path, "token", "Empleado");
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/establecimientos", "/qr.png", "/anular-pago"})
  void clienteCannotOpenEmployeeOnlyQrScreens(String path) throws Exception {
    givenRequest(path, "token", "Cliente");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/establecimientos", "/qr.png", "/anular-pago", "/comprobante", "/historial-pagos"})
  void empleadoOpensQrScreens(String path) throws Exception {
    givenRequest(path, "token", "Empleado");
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  @Test
  void empleadoCannotPayWithQr() throws Exception {
    givenRequest("/pago-qr", "token", "Empleado");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"cliente", "CLIENTE", " Cliente"})
  void pagoQrRoleMustMatchExactly(String tipoUsuario) throws Exception {
    givenRequest("/pago-qr", "token", tipoUsuario);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @Test
  void sessionWithoutRoleCannotPayWithQr() throws Exception {
    givenRequest("/pago-qr", "token", null);
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/pago-qr", "/comprobante", "/historial-pagos"})
  void clienteOpensQrPaymentScreens(String path) throws Exception {
    givenRequest(path, "token", "Cliente");
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/admin-agencias", "/admin-agencias/estado"})
  void clienteCannotAdministerAgencies(String path) throws Exception {
    givenRequest(path, "token", "Cliente");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/admin-agencias", "/admin-agencias/estado"})
  void agencyAdministrationRoleMustMatchExactly(String path) throws Exception {
    givenRequest(path, "token", "empleado");
    filter.doFilter(request, response, chain);
    assertBlockedTo("/menu");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/admin-agencias", "/admin-agencias/estado"})
  void empleadoAdministersAgencies(String path) throws Exception {
    givenRequest(path, "token", "Empleado");
    filter.doFilter(request, response, chain);
    assertPassesThrough();
  }

  // The agencies map is public (S19): no pattern of the filter covers it, so no login is asked
  @ParameterizedTest
  @ValueSource(strings = {"/agencias", "/api/agencias"})
  void publicAgencyPathsAreNotProtected(String path) {
    List<String> patterns = List.of(AuthFilter.class.getAnnotation(WebFilter.class).urlPatterns());
    assertFalse(patterns.contains(path), patterns.toString());
    // No wildcard mapping ("/*", "/api/*", ...) may catch them either
    assertTrue(patterns.stream().noneMatch(p -> p.endsWith("*") || p.startsWith("*")), patterns.toString());
  }
}
