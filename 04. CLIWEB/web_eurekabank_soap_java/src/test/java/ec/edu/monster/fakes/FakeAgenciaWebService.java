package ec.edu.monster.fakes;

import ec.edu.monster.ws.agencia.AgenciaDTO;
import ec.edu.monster.ws.agencia.AgenciaPublicaDTO;
import ec.edu.monster.ws.agencia.AgenciaResponseDTO;
import ec.edu.monster.ws.agencia.AgenciaWebService;
import ec.edu.monster.ws.agencia.ConsultaAgenciasPublicasResponseDTO;
import ec.edu.monster.ws.agencia.ConsultaAgenciasResponseDTO;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.jws.WebService;
import java.math.BigDecimal;

/**
 * Fake AgenciaWebService with the messages of the real server. It records the last call
 * ("operation|token|params...") so tests can check what the client sent.
 * listarAgenciasActivas is public (no token). Employee token (FakeLoginWebService.TOKEN):
 * registers, lists every agency and changes their state.
 * Known data:
 *   AGE001 Centro (ACTIVA), AGE002 Norte (ACTIVA), AGE009 Sur (INACTIVA, only in listarAgencias)
 *   CODIGO_DUPLICADO cannot be registered again; any code other than AGE001/AGE002/AGE009 does not exist
 */
@WebService(
    endpointInterface = "ec.edu.monster.ws.agencia.AgenciaWebService",
    serviceName = "AgenciaWebService",
    portName = "AgenciaWebServicePort",
    targetNamespace = "http://ws.monster.edu.ec/")
public class FakeAgenciaWebService implements AgenciaWebService {
  public static final String CODIGO_DUPLICADO = "AGE001";
  public static final String TOKEN_INVALIDO = "Token inválido o sesión expirada";
  public static final String NO_PERMITIDO = "Operación no permitida para su perfil";

  public volatile String lastCall;

  @Override
  public ConsultaAgenciasPublicasResponseDTO listarAgenciasActivas() {
    lastCall = "listarAgenciasActivas";
    ConsultaAgenciasPublicasResponseDTO r = new ConsultaAgenciasPublicasResponseDTO();
    r.getAgencias().add(publica("AGE001", "Agencia Centro", "Av. Amazonas N24-03", "Quito",
        "-0.2201640", "-78.5123270"));
    r.getAgencias().add(publica("AGE002", "Agencia Norte", "Av. de la Prensa N45-10", "Quito",
        "-0.1518200", "-78.4841200"));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de agencias exitosa");
    return r;
  }

  @Override
  public AgenciaResponseDTO registrarAgencia(String token, String codigo, String nombre,
      String direccion, String ciudad, String provincia, String telefono, String correo,
      BigDecimal latitud, BigDecimal longitud, String horario, String servicios) {
    lastCall = String.join("|", "registrarAgencia", token, codigo, nombre, direccion, ciudad,
        provincia, telefono, correo, plain(latitud), plain(longitud), horario, servicios);
    AgenciaResponseDTO r = new AgenciaResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    if (CODIGO_DUPLICADO.equals(codigo)) {
      r.setMensaje("El código de agencia ya existe");
      return r;
    }
    AgenciaDTO a = agencia(6, codigo, nombre, direccion, ciudad, provincia, latitud, longitud, "ACTIVA",
        "2026-12-08T10:15:00");
    a.setTelefono(telefono);
    a.setCorreo(correo);
    a.setHorario(horario);
    a.setServicios(servicios);
    r.setAgencia(a);
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Agencia registrada correctamente");
    return r;
  }

  @Override
  public ConsultaAgenciasResponseDTO listarAgencias(String token) {
    lastCall = "listarAgencias|" + token;
    ConsultaAgenciasResponseDTO r = new ConsultaAgenciasResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    r.getAgencias().add(agencia(1, "AGE001", "Agencia Centro", "Av. Amazonas N24-03", "Quito",
        "Pichincha", new BigDecimal("-0.2201640"), new BigDecimal("-78.5123270"), "ACTIVA",
        "2026-12-01T08:00:00"));
    r.getAgencias().add(agencia(9, "AGE009", "Agencia Sur", "Av. Maldonado S12-40", "Quito",
        "Pichincha", new BigDecimal("-0.2850000"), new BigDecimal("-78.5450000"), "INACTIVA",
        "2026-12-02T09:30:00"));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de agencias exitosa");
    return r;
  }

  @Override
  public AgenciaResponseDTO cambiarEstadoAgencia(String token, String codigo, String estado) {
    lastCall = "cambiarEstadoAgencia|" + token + "|" + codigo + "|" + estado;
    AgenciaResponseDTO r = new AgenciaResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    if (!"AGE001".equals(codigo) && !"AGE002".equals(codigo) && !"AGE009".equals(codigo)) {
      r.setMensaje("La agencia no existe");
      return r;
    }
    r.setAgencia(agencia(9, codigo, "Agencia Sur", "Av. Maldonado S12-40", "Quito", "Pichincha",
        new BigDecimal("-0.2850000"), new BigDecimal("-78.5450000"), estado, "2026-12-02T09:30:00"));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Estado de la agencia actualizado correctamente");
    return r;
  }

  private static String soloEmpleado(String token) {
    if (!FakeLoginWebService.TOKEN.equals(token) && !FakeLoginWebService.TOKEN_CLIENTE.equals(token)) {
      return TOKEN_INVALIDO;
    }
    return FakeLoginWebService.TOKEN.equals(token) ? null : NO_PERMITIDO;
  }

  private static String plain(BigDecimal valor) {
    return valor == null ? null : valor.toPlainString();
  }

  private static AgenciaPublicaDTO publica(String codigo, String nombre, String direccion,
      String ciudad, String latitud, String longitud) {
    AgenciaPublicaDTO a = new AgenciaPublicaDTO();
    a.setCodigo(codigo);
    a.setNombre(nombre);
    a.setDireccion(direccion);
    a.setCiudad(ciudad);
    a.setProvincia("Pichincha");
    a.setTelefono("022456789");
    a.setCorreo("centro@eurekabank.ec");
    a.setHorario("Lunes a viernes 08:30-17:00");
    a.setServicios("Depósitos, retiros, transferencias");
    a.setLatitud(new BigDecimal(latitud));
    a.setLongitud(new BigDecimal(longitud));
    return a;
  }

  private static AgenciaDTO agencia(int id, String codigo, String nombre, String direccion,
      String ciudad, String provincia, BigDecimal latitud, BigDecimal longitud, String estado,
      String fecha) {
    AgenciaDTO a = new AgenciaDTO();
    a.setIdAgencia(id);
    a.setCodigo(codigo);
    a.setNombre(nombre);
    a.setDireccion(direccion);
    a.setCiudad(ciudad);
    a.setProvincia(provincia);
    a.setTelefono("022456789");
    a.setCorreo("agencia@eurekabank.ec");
    a.setHorario("Lunes a viernes 08:30-17:00");
    a.setServicios("Depósitos, retiros");
    a.setLatitud(latitud);
    a.setLongitud(longitud);
    a.setEstadoAgencia(estado);
    a.setEmpleadoRegistro("cajero");
    a.setFechaRegistro(fecha);
    return a;
  }
}
