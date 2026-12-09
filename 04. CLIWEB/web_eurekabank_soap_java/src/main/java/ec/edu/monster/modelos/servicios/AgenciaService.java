package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.ws.agencia.AgenciaDTO;
import ec.edu.monster.ws.agencia.AgenciaPublicaDTO;
import ec.edu.monster.ws.agencia.AgenciaResponseDTO;
import ec.edu.monster.ws.agencia.AgenciaWebService;
import ec.edu.monster.ws.agencia.AgenciaWebService_Service;
import ec.edu.monster.ws.agencia.ConsultaAgenciasPublicasResponseDTO;
import ec.edu.monster.ws.agencia.ConsultaAgenciasResponseDTO;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Client-side access to the SOAP AgenciaWebService (bank agencies and the routes map).
 * listarAgenciasActivas is public (no token); the other operations need the token of an
 * Empleado, the server decides it. Answers are turned into view models; a connection
 * failure becomes estado = ERROR.
 */
public class AgenciaService {
  // Address taken from config.properties, not from the WSDL soap:address
  private static final String ENDPOINT = WsConfig.getEndpoint("AgenciaWebService");
  private static final String SIN_CONEXION = "No se pudo conectar con el servidor: " + ENDPOINT;

  // Created once and shared: parsing the WSDL is expensive, the Service is thread-safe
  private static final AgenciaWebService_Service SERVICE = new AgenciaWebService_Service();

  /** ACTIVA agencies with valid coordinates, public data only (no session needed). */
  public ListaAgenciasPublicas listarAgenciasActivas() {
    return call(port -> publicas(port.listarAgenciasActivas()), ListaAgenciasPublicas::error);
  }

  /** Registers a new ACTIVA agency (Empleado). */
  public ResultadoAgencia registrarAgencia(String token, String codigo, String nombre, String direccion,
      String ciudad, String provincia, String telefono, String correo, BigDecimal latitud,
      BigDecimal longitud, String horario, String servicios) {
    return call(port -> resultado(port.registrarAgencia(token, codigo, nombre, direccion, ciudad,
        provincia, telefono, correo, latitud, longitud, horario, servicios),
        "No se pudo registrar la agencia"), ResultadoAgencia::error);
  }

  /** Every agency, active or not (Empleado). */
  public ListaAgencias listarAgencias(String token) {
    return call(port -> lista(port.listarAgencias(token)), ListaAgencias::error);
  }

  /** Activates or deactivates an agency, estado ACTIVA | INACTIVA (Empleado). */
  public ResultadoAgencia cambiarEstadoAgencia(String token, String codigo, String estado) {
    return call(port -> resultado(port.cambiarEstadoAgencia(token, codigo, estado),
        "No se pudo cambiar el estado de la agencia"), ResultadoAgencia::error);
  }

  /**
   * Shared logic of every operation: create the port, run it and turn a connection failure
   * (server down, wrong address in config.properties, network error) into an error answer.
   */
  private <R> R call(Function<AgenciaWebService, R> operation,
      BiFunction<EstadosEnum, String, R> error) {
    try {
      return operation.apply(createPort());
    } catch (WebServiceException e) {
      return error.apply(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  // Generated DTOs -> view models; a failed answer carries no data

  private static ListaAgenciasPublicas publicas(ConsultaAgenciasPublicasResponseDTO r) {
    if (r == null) {
      return ListaAgenciasPublicas.error(EstadosEnum.ERROR, "No se pudieron consultar las agencias");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return ListaAgenciasPublicas.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<AgenciaPublica> filas = new ArrayList<>();
    for (AgenciaPublicaDTO a : r.getAgencias()) {
      if (a != null) {
        filas.add(new AgenciaPublica(a.getCodigo(), a.getNombre(), a.getDireccion(), a.getCiudad(),
            a.getProvincia(), a.getTelefono(), a.getCorreo(), a.getHorario(), a.getServicios(),
            a.getLatitud(), a.getLongitud()));
      }
    }
    return new ListaAgenciasPublicas(EstadosEnum.OK, r.getMensaje(), filas);
  }

  private static ListaAgencias lista(ConsultaAgenciasResponseDTO r) {
    if (r == null) {
      return ListaAgencias.error(EstadosEnum.ERROR, "No se pudieron consultar las agencias");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return ListaAgencias.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<Agencia> filas = new ArrayList<>();
    for (AgenciaDTO a : r.getAgencias()) {
      if (a != null) {
        filas.add(agencia(a));
      }
    }
    return new ListaAgencias(EstadosEnum.OK, r.getMensaje(), filas);
  }

  private static ResultadoAgencia resultado(AgenciaResponseDTO r, String sinRespuesta) {
    if (r == null) {
      return ResultadoAgencia.error(EstadosEnum.ERROR, sinRespuesta);
    }
    if (r.getEstado() != EstadosEnum.OK || r.getAgencia() == null) {
      return ResultadoAgencia.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new ResultadoAgencia(EstadosEnum.OK, r.getMensaje(), agencia(r.getAgencia()));
  }

  private static Agencia agencia(AgenciaDTO a) {
    return new Agencia(a.getIdAgencia(), a.getCodigo(), a.getNombre(), a.getDireccion(), a.getCiudad(),
        a.getProvincia(), a.getTelefono(), a.getCorreo(), a.getLatitud(), a.getLongitud(),
        a.getHorario(), a.getServicios(), a.getEstadoAgencia(), a.getEmpleadoRegistro(),
        Formatos.fecha(a.getFechaRegistro()));
  }

  // A port (proxy) is not guaranteed to be thread-safe, so each call gets its own
  private AgenciaWebService createPort() {
    AgenciaWebService port = SERVICE.getAgenciaWebServicePort();
    // Overrides the address hardcoded in the WSDL with the configured one
    ((BindingProvider) port).getRequestContext()
        .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, ENDPOINT);
    return port;
  }
}
