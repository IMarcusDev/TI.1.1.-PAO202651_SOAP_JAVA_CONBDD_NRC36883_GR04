package ec.edu.monster.ws;

import ec.edu.monster.controladores.AgenciaController;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.dto.AgenciaDTO;
import ec.edu.monster.modelos.dto.AgenciaPublicaDTO;
import ec.edu.monster.modelos.dto.AgenciaResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaAgenciasPublicasResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaAgenciasResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;

/**
 * Agencias del banco para el mapa (Parte 3 del taller Mashup). listarAgenciasActivas
 * es pública; las demás operaciones son del empleado y reciben primero el token de la
 * sesión. Los errores se devuelven con estado ERROR y el mensaje en español.
 */
@WebService(serviceName = "AgenciaWebService")
public class AgenciaWebService {
  // Sin token. Solo agencias ACTIVA con coordenadas válidas y sin datos administrativos.
  @WebMethod(operationName = "listarAgenciasActivas")
  public ConsultaAgenciasPublicasResponseDTO listarAgenciasActivas() {
    try {
      ConsultaAgenciasPublicasResponseDTO respuesta = new ConsultaAgenciasPublicasResponseDTO(
        EstadosEnum.OK, "Consulta de agencias exitosa"
      );
      for (Agencia a : AgenciaController.listarAgenciasActivas())
        respuesta.getAgencias().add(AgenciaPublicaDTO.desde(a));
      return respuesta;
    } catch (Exception e) {
      return new ConsultaAgenciasPublicasResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Empleado. La agencia queda ACTIVA.
  @WebMethod(operationName = "registrarAgencia")
  public AgenciaResponseDTO registrarAgencia(
    @WebParam(name = "token") String token,
    @WebParam(name = "codigo") String codigo,
    @WebParam(name = "nombre") String nombre,
    @WebParam(name = "direccion") String direccion,
    @WebParam(name = "ciudad") String ciudad,
    @WebParam(name = "provincia") String provincia,
    @WebParam(name = "telefono") String telefono,
    @WebParam(name = "correo") String correo,
    @WebParam(name = "latitud") BigDecimal latitud,
    @WebParam(name = "longitud") BigDecimal longitud,
    @WebParam(name = "horario") String horario,
    @WebParam(name = "servicios") String servicios
  ) {
    try {
      Agencia a = AgenciaController.registrarAgencia(
        TokenService.getSesion(token), codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud,
        longitud, horario, servicios
      );
      return respuesta(a, "Agencia registrada correctamente");
    } catch (Exception e) {
      return new AgenciaResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Empleado. Todas las agencias, activas e inactivas.
  @WebMethod(operationName = "listarAgencias")
  public ConsultaAgenciasResponseDTO listarAgencias(@WebParam(name = "token") String token) {
    try {
      ConsultaAgenciasResponseDTO respuesta = new ConsultaAgenciasResponseDTO(
        EstadosEnum.OK, "Consulta de agencias exitosa"
      );
      for (Agencia a : AgenciaController.listarAgencias(TokenService.getSesion(token)))
        respuesta.getAgencias().add(AgenciaDTO.desde(a));
      return respuesta;
    } catch (Exception e) {
      return new ConsultaAgenciasResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Empleado. estado: ACTIVA o INACTIVA.
  @WebMethod(operationName = "cambiarEstadoAgencia")
  public AgenciaResponseDTO cambiarEstadoAgencia(
    @WebParam(name = "token") String token,
    @WebParam(name = "codigo") String codigo,
    @WebParam(name = "estado") String estado
  ) {
    try {
      Agencia a = AgenciaController.cambiarEstadoAgencia(TokenService.getSesion(token), codigo, estado);
      return respuesta(a, "Estado de la agencia actualizado correctamente");
    } catch (Exception e) {
      return new AgenciaResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  private static AgenciaResponseDTO respuesta(Agencia a, String mensaje) {
    AgenciaResponseDTO respuesta = new AgenciaResponseDTO(EstadosEnum.OK, mensaje);
    respuesta.setAgencia(AgenciaDTO.desde(a));
    return respuesta;
  }
}
