package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Agencia;
import java.math.BigDecimal;

/**
 * Agencia como la ve el empleado (registrar, listar y cambiar el estado), con los
 * datos administrativos.
 */
public class AgenciaDTO {
  private int idAgencia;
  private String codigo;
  private String nombre;
  private String direccion;
  private String ciudad;
  private String provincia;
  private String telefono;
  private String correo;
  private BigDecimal latitud;
  private BigDecimal longitud;
  private String horario;
  private String servicios;
  private String estadoAgencia;
  private String empleadoRegistro;
  private String fechaRegistro;

  public AgenciaDTO() {
  }

  public static AgenciaDTO desde(Agencia a) {
    AgenciaDTO dto = new AgenciaDTO();
    dto.idAgencia = a.id();
    dto.codigo = a.codigo();
    dto.nombre = a.nombre();
    dto.direccion = a.direccion();
    dto.ciudad = a.ciudad();
    dto.provincia = a.provincia();
    dto.telefono = a.telefono();
    dto.correo = a.correo();
    dto.latitud = a.latitud();
    dto.longitud = a.longitud();
    dto.horario = a.horario();
    dto.servicios = a.servicios();
    dto.estadoAgencia = a.estado();
    dto.empleadoRegistro = a.empleadoRegistro();
    dto.fechaRegistro = PagoDTO.fecha(a.fechaRegistro());
    return dto;
  }

  public int getIdAgencia() {
    return idAgencia;
  }

  public void setIdAgencia(int idAgencia) {
    this.idAgencia = idAgencia;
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

  public String getEstadoAgencia() {
    return estadoAgencia;
  }

  public void setEstadoAgencia(String estadoAgencia) {
    this.estadoAgencia = estadoAgencia;
  }

  public String getEmpleadoRegistro() {
    return empleadoRegistro;
  }

  public void setEmpleadoRegistro(String empleadoRegistro) {
    this.empleadoRegistro = empleadoRegistro;
  }

  public String getFechaRegistro() {
    return fechaRegistro;
  }

  public void setFechaRegistro(String fechaRegistro) {
    this.fechaRegistro = fechaRegistro;
  }
}
