package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * One agency as the employee administers it (both states). The registration date is already
 * formatted (dd/MM/yyyy HH:mm).
 * Read by admin-agencias.jsp through EL, which (Jakarta EE 10) does not resolve record
 * accessors: every property the view uses has a JavaBean getter.
 */
public record Agencia(
    int id,
    String codigo,
    String nombre,
    String direccion,
    String ciudad,
    String provincia,
    String telefono,
    String correo,
    BigDecimal latitud,
    BigDecimal longitud,
    String horario,
    String servicios,
    String estado,
    String empleadoRegistro,
    String fechaRegistro) {

  public static final String ACTIVA = "ACTIVA";
  public static final String INACTIVA = "INACTIVA";

  public int getId() {
    return id;
  }

  public String getCodigo() {
    return codigo;
  }

  public String getNombre() {
    return nombre;
  }

  public String getDireccion() {
    return direccion;
  }

  public String getCiudad() {
    return ciudad;
  }

  public String getProvincia() {
    return provincia;
  }

  public String getTelefono() {
    return telefono;
  }

  public String getCorreo() {
    return correo;
  }

  public BigDecimal getLatitud() {
    return latitud;
  }

  public BigDecimal getLongitud() {
    return longitud;
  }

  public String getHorario() {
    return horario;
  }

  public String getServicios() {
    return servicios;
  }

  public String getEstado() {
    return estado;
  }

  public boolean isActiva() {
    return ACTIVA.equals(estado);
  }

  public String getEmpleadoRegistro() {
    return empleadoRegistro;
  }

  public String getFechaRegistro() {
    return fechaRegistro;
  }
}
