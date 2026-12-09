package ec.edu.monster.modelos.dto;

/**
 * One merchant registered by an employee, with the content of its payment QR code.
 * The registration date is already formatted (dd/MM/yyyy HH:mm).
 * Read by establecimientos.jsp through EL, which (Jakarta EE 10) does not resolve record
 * accessors: every property the view uses has a JavaBean getter.
 */
public record Establecimiento(
    int id,
    String nombre,
    String ruc,
    String direccion,
    String telefono,
    String correo,
    String cuentaReceptora,
    String estado,
    String empleadoRegistro,
    String fechaRegistro,
    String contenidoQr) {

  public int getId() {
    return id;
  }

  public String getNombre() {
    return nombre;
  }

  public String getRuc() {
    return ruc;
  }

  public String getDireccion() {
    return direccion;
  }

  public String getTelefono() {
    return telefono;
  }

  public String getCorreo() {
    return correo;
  }

  public String getCuentaReceptora() {
    return cuentaReceptora;
  }

  public String getEstado() {
    return estado;
  }

  public boolean isActivo() {
    return "ACTIVO".equals(estado);
  }

  public String getEmpleadoRegistro() {
    return empleadoRegistro;
  }

  public String getFechaRegistro() {
    return fechaRegistro;
  }

  public String getContenidoQr() {
    return contenidoQr;
  }
}
