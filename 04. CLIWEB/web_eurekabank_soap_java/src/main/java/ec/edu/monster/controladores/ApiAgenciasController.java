package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.servicios.AgenciaService;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonStructure;
import jakarta.json.JsonWriter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Public JSON endpoint of the agencies map (no login, not mapped by AuthFilter).
 * GET /api/agencias -> [{codigo, nombre, direccion, ciudad, provincia, telefono, correo,
 *                       horario, servicios, latitud, longitud}, ...]
 * Only ACTIVA agencies with valid coordinates and only their public data; the coordinates are
 * JSON numbers. Server error or server down -> 503 {"error": generic message}; the cause is only logged. Never cached.
 * The client location never reaches this endpoint: routes are asked by the browser to OSRM.
 */
@WebServlet(name = "ApiAgenciasController", urlPatterns = {"/api/agencias"})
public class ApiAgenciasController extends HttpServlet {
  private static final Logger LOG = Logger.getLogger(ApiAgenciasController.class.getName());
  private static final String ERROR_PUBLICO = "No se pudieron consultar las agencias";

  private final transient AgenciaService agenciaService;

  public ApiAgenciasController() {
    this(new AgenciaService());
  }

  // Used by the tests to inject a mock model
  ApiAgenciasController(AgenciaService agenciaService) {
    this.agenciaService = agenciaService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    response.setContentType("application/json; charset=UTF-8");
    response.setHeader("Cache-Control", "no-store");

    ListaAgenciasPublicas lista = agenciaService.listarAgenciasActivas();
    if (lista == null || lista.estado() != EstadosEnum.OK) {
      response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
      // Public endpoint: the real cause (it may hold the SOAP address) only goes to the log
      LOG.warning("No se pudieron consultar las agencias: "
          + (lista == null ? "sin respuesta" : lista.mensaje()));
      write(response, Json.createObjectBuilder().add("error", ERROR_PUBLICO).build());
      return;
    }

    JsonArrayBuilder agencias = Json.createArrayBuilder();
    for (AgenciaPublica a : lista.agencias()) {
      // MAP12: the server already filters them; a bad one is skipped and only its code is logged
      if (!a.tieneCoordenadasValidas()) {
        LOG.warning("Agencia " + a.codigo() + " excluida del mapa: coordenadas inválidas");
        continue;
      }
      agencias.add(agencia(a));
    }
    write(response, agencias.build());
  }

  private static JsonObjectBuilder agencia(AgenciaPublica a) {
    JsonObjectBuilder o = Json.createObjectBuilder();
    add(o, "codigo", a.codigo());
    add(o, "nombre", a.nombre());
    add(o, "direccion", a.direccion());
    add(o, "ciudad", a.ciudad());
    add(o, "provincia", a.provincia());
    add(o, "telefono", a.telefono());
    add(o, "correo", a.correo());
    add(o, "horario", a.horario());
    add(o, "servicios", a.servicios());
    o.add("latitud", a.latitud());
    o.add("longitud", a.longitud());
    return o;
  }

  // Missing text is JSON null, never the string "null"
  private static void add(JsonObjectBuilder o, String campo, String valor) {
    if (valor == null) {
      o.addNull(campo);
    } else {
      o.add(campo, valor);
    }
  }

  private static void write(HttpServletResponse response, JsonStructure json) throws IOException {
    try (JsonWriter writer = Json.createWriter(response.getWriter())) {
      writer.write(json);
    }
  }
}
