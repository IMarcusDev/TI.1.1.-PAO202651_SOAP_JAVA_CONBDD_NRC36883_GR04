package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.servicios.CodigoQrService;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

/** GET /qr.png?contenido=... draws the merchant QR as PNG; anything else is a 400. */
class QrControllerTest {
  private static final String CTX = "/web_eurekabank_soap_java";
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

  private final QrController controller = new QrController();
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final ServletOutputStream out = mock(ServletOutputStream.class);
  private final HttpSession session = mock(HttpSession.class);

  @BeforeEach
  void setUp() throws Exception {
    when(request.getContextPath()).thenReturn(CTX);
    when(request.getSession(false)).thenReturn(session);
    when(session.getAttribute("token")).thenReturn("abc123");
    when(response.getOutputStream()).thenReturn(out);
  }

  @Test
  void withoutSessionGoesToLogin() throws Exception {
    when(request.getSession(false)).thenReturn(null);
    when(request.getParameter("contenido")).thenReturn(QR);

    controller.doGet(request, response);

    verify(response).sendRedirect(CTX + "/login");
    verify(response, never()).getOutputStream();
  }

  @Test
  void validContentIsWrittenAsPng() throws Exception {
    when(request.getParameter("contenido")).thenReturn(QR);

    controller.doGet(request, response);

    ArgumentCaptor<byte[]> bytes = ArgumentCaptor.forClass(byte[].class);
    verify(out).write(bytes.capture());
    assertArrayEquals(CodigoQrService.png(QR), bytes.getValue());
    verify(response).setContentType("image/png");
    verify(response).setContentLength(bytes.getValue().length);
    verify(response).setHeader("Cache-Control", "private, max-age=3600");
    verify(response, never()).sendError(anyInt());
    verify(response, never()).sendError(anyInt(), anyString());
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "EUREKABANK|PAY|no-es-uuid", "00100001", "<script>"})
  void invalidContentIsABadRequest(String contenido) throws Exception {
    when(request.getParameter("contenido")).thenReturn(contenido);

    controller.doGet(request, response);

    verify(response).sendError(400, "El código QR no tiene un formato válido");
    verify(response, never()).getOutputStream();
    verify(response, never()).setContentType("image/png");
  }
}
