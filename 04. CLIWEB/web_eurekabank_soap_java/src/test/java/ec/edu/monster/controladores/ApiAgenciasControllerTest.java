package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * GET /api/agencias (public, no session): the active agencies as a JSON array with only the
 * public fields and the coordinates as JSON numbers; a server error or a server down is a 503
 * with {"error": message}. The answer is never cached.
 */
class ApiAgenciasControllerTest {
  private static final Set<String> CAMPOS = Set.of("codigo", "nombre", "direccion", "ciudad",
      "provincia", "telefono", "correo", "horario", "servicios", "latitud", "longitud");

  private final AgenciaService service = mock(AgenciaService.class);
  private final ApiAgenciasController controller = new ApiAgenciasController(service);
  private final HttpServletRequest request = mock(HttpServletRequest.class);
  private final HttpServletResponse response = mock(HttpServletResponse.class);
  private final StringWriter body = new StringWriter();

  @BeforeEach
  void setUp() throws Exception {
    when(response.getWriter()).thenReturn(new PrintWriter(body));
  }

  private static AgenciaPublica agencia(String codigo, String latitud, String longitud) {
    return new AgenciaPublica(codigo, "Agencia " + codigo, "Av. Amazonas N24-03", "Quito",
        "Pichincha", "022456789", "centro@eurekabank.ec", "Lunes a viernes 08:30-17:00",
        "Depósitos, retiros", latitud == null ? null : new BigDecimal(latitud),
        longitud == null ? null : new BigDecimal(longitud));
  }

  private String json() {
    return body.toString();
  }

  private JsonArray array() {
    try (JsonReader reader = Json.createReader(new StringReader(json()))) {
      return reader.readArray();
    }
  }

  private void assertJsonHeaders() {
    verify(response).setContentType("application/json; charset=UTF-8");
    verify(response).setHeader("Cache-Control", "no-store");
  }

  @Test
  void activeAgenciesAreAJsonArrayWithOnlyThePublicFields() throws Exception {
    when(service.listarAgenciasActivas()).thenReturn(new ListaAgenciasPublicas(EstadosEnum.OK,
        "Consulta de agencias exitosa", List.of(agencia("AGE001", "-0.2201640", "-78.5123270"),
            agencia("AGE002", "-0.1518200", "-78.4841200"))));

    controller.doGet(request, response);

    assertJsonHeaders();
    verify(response, never()).setStatus(anyInt());
    JsonArray agencias = array();
    assertEquals(2, agencias.size());
    JsonObject a = agencias.getJsonObject(0);
    assertEquals(CAMPOS, a.keySet());
    assertEquals("AGE001", a.getString("codigo"));
    assertEquals("Agencia AGE001", a.getString("nombre"));
    assertEquals("Av. Amazonas N24-03", a.getString("direccion"));
    assertEquals("Quito", a.getString("ciudad"));
    assertEquals("Pichincha", a.getString("provincia"));
    assertEquals("022456789", a.getString("telefono"));
    assertEquals("centro@eurekabank.ec", a.getString("correo"));
    assertEquals("Lunes a viernes 08:30-17:00", a.getString("horario"));
    assertEquals("Depósitos, retiros", a.getString("servicios"));
    assertEquals(JsonValue.ValueType.NUMBER, a.get("latitud").getValueType());
    assertEquals(new BigDecimal("-0.2201640"), a.getJsonNumber("latitud").bigDecimalValue());
    assertEquals(new BigDecimal("-78.5123270"), a.getJsonNumber("longitud").bigDecimalValue());
    assertEquals("AGE002", agencias.getJsonObject(1).getString("codigo"));
    // No session is needed or created by a public endpoint
    verify(request, never()).getSession();
    verify(request, never()).getSession(anyBoolean());
  }

  @Test
  void noActiveAgenciesIsAnEmptyArray() throws Exception {
    when(service.listarAgenciasActivas()).thenReturn(
        new ListaAgenciasPublicas(EstadosEnum.OK, "Consulta de agencias exitosa", List.of()));

    controller.doGet(request, response);

    assertJsonHeaders();
    assertEquals("[]", json());
  }

  @Test
  void missingOptionalTextIsJsonNull() throws Exception {
    AgenciaPublica sinContacto = new AgenciaPublica("AGE003", "Agencia Valle", "Av. Ilaló", "Sangolquí",
        "Pichincha", null, null, null, null, new BigDecimal("-0.292"), new BigDecimal("-78.459"));
    when(service.listarAgenciasActivas()).thenReturn(
        new ListaAgenciasPublicas(EstadosEnum.OK, "ok", List.of(sinContacto)));

    controller.doGet(request, response);

    JsonObject a = array().getJsonObject(0);
    assertEquals(CAMPOS, a.keySet());
    assertTrue(a.isNull("telefono"));
    assertTrue(a.isNull("correo"));
    assertTrue(a.isNull("horario"));
    assertTrue(a.isNull("servicios"));
  }

  // MAP12: an agency without valid coordinates is left out (the server already filters them)
  @Test
  void agenciesWithInvalidCoordinatesAreSkipped() throws Exception {
    when(service.listarAgenciasActivas()).thenReturn(new ListaAgenciasPublicas(EstadosEnum.OK, "ok",
        List.of(agencia("AGE001", "-0.2201640", "-78.5123270"), agencia("AGE004", null, "-78.5"),
            agencia("AGE005", "0", "0"), agencia("AGE006", "91", "-78.5"),
            agencia("AGE007", "-0.2", "-181"))));

    controller.doGet(request, response);

    JsonArray agencias = array();
    assertEquals(1, agencias.size());
    assertEquals("AGE001", agencias.getJsonObject(0).getString("codigo"));
  }

  @Test
  void serverErrorIsA503WithoutInternalDetails() throws Exception {
    when(service.listarAgenciasActivas()).thenReturn(ListaAgenciasPublicas.error(EstadosEnum.ERROR,
        "No se pudo conectar con el servidor: http://localhost:8080/WS_EUREKABANK_JAVA_SOAP/AgenciaWebService"));

    controller.doGet(request, response);

    verify(response).setStatus(503);
    assertJsonHeaders();
    try (JsonReader reader = Json.createReader(new StringReader(json()))) {
      JsonObject error = reader.readObject();
      assertEquals(Set.of("error"), error.keySet());
      // Public endpoint: the SOAP address is internal information and must not leak (S22)
      assertEquals("No se pudieron consultar las agencias", error.getString("error"));
    }
  }

  @Test
  void missingAnswerIsA503() throws Exception {
    when(service.listarAgenciasActivas()).thenReturn(null);

    controller.doGet(request, response);

    verify(response).setStatus(503);
    assertEquals("{\"error\":\"No se pudieron consultar las agencias\"}", json());
  }
}
