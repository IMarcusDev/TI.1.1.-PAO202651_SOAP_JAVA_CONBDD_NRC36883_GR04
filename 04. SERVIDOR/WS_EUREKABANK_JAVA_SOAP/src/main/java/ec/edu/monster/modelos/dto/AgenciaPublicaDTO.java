package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Agencia;
import java.math.BigDecimal;

/**
 * Agencia como la ve cualquiera en el mapa, sin iniciar sesión. Solo datos de
 * contacto y ubicación: nunca el estado, el empleado que la registró ni la fecha
 * de registro (información administrativa interna).
 */
public class AgenciaPublicaDTO {
  private String codigo;
  private String nombre;
  private String direccion;
  private String ciudad;
  private String provincia;
  private String telefono;
  private String correo;
  private String horario;
  private String servicios;
  private BigDecimal latitud;
  private BigDecimal longitud;

  public AgenciaPublicaDTO() {
  }

  public static AgenciaPublicaDTO desde(Agencia a) {
    AgenciaPublicaDTO dto = new AgenciaPublicaDTO();
    dto.codigo = a.codigo();
    dto.nombre = a.nombre();
    dto.direccion = a.direccion();
    dto.ciudad = a.ciudad();
    dto.provincia = a.provincia();
    dto.telefono = a.telefono();
    dto.correo = a.correo();
    dto.horario = a.horario();
    dto.servicios = a.servicios();
    dto.latitud = a.latitud();
    dto.longitud = a.longitud();
    return dto;
  }

  public String getCodigo() {
    return codigo;
  }

  public void setCodigo(String codigo) {
    this.codigo = codigo;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public String getCiudad() {
    return ciudad;
  }

  public void setCiudad(String ciudad) {
    this.ciudad = ciudad;
  }

  public String getProvincia() {
    return provincia;
  }

  public void setProvincia(String provincia) {
    this.provincia = provincia;
  }

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String telefono) {
    this.telefono = telefono;
  }

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String correo) {
    this.correo = correo;
  }

  public String getHorario() {
    return horario;
  }

  public void setHorario(String horario) {
    this.horario = horario;
  }

  public String getServicios() {
    return servicios;
  }

  public void setServicios(String servicios) {
    this.servicios = servicios;
  }

  public BigDecimal getLatitud() {
    return latitud;
  }

  public void setLatitud(BigDecimal latitud) {
    this.latitud = latitud;
  }

  public BigDecimal getLongitud() {
    return longitud;
  }

  public void setLongitud(BigDecimal longitud) {
    this.longitud = longitud;
  }
}
