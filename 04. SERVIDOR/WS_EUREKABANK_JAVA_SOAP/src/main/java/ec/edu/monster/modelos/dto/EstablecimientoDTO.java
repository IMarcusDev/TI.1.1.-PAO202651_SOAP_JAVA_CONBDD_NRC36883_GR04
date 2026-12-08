package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.servicios.CodigoQrService;

/**
 * Establecimiento como lo ve el empleado (registrar y listar), con el contenido de
 * su QR activo (vacío si no tiene uno vigente).
 */
public class EstablecimientoDTO {
  private int idEstablecimiento;
  private String nombre;
  private String ruc;
  private String direccion;
  private String telefono;
  private String correo;
  private String cuentaReceptora;
  private String estadoEstablecimiento;
  private String empleadoRegistro;
  private String fechaRegistro;
  private String contenidoQr;

  public EstablecimientoDTO() {
  }

  public static EstablecimientoDTO desde(Establecimiento e) {
    EstablecimientoDTO dto = new EstablecimientoDTO();
    dto.idEstablecimiento = e.id();
    dto.nombre = e.nombre();
    dto.ruc = e.ruc();
    dto.direccion = e.direccion();
    dto.telefono = e.telefono();
    dto.correo = e.correo();
    dto.cuentaReceptora = e.cuentaReceptora();
    dto.estadoEstablecimiento = e.estado();
    dto.empleadoRegistro = e.empleadoRegistro();
    dto.fechaRegistro = PagoDTO.fecha(e.fechaRegistro());
    dto.contenidoQr = e.tokenQr() == null ? "" : CodigoQrService.contenido(e.tokenQr());
    return dto;
  }

  public int getIdEstablecimiento() {
    return idEstablecimiento;
  }

  public void setIdEstablecimiento(int idEstablecimiento) {
    this.idEstablecimiento = idEstablecimiento;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getRuc() {
    return ruc;
  }

  public void setRuc(String ruc) {
    this.ruc = ruc;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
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

  public String getCuentaReceptora() {
    return cuentaReceptora;
  }

  public void setCuentaReceptora(String cuentaReceptora) {
    this.cuentaReceptora = cuentaReceptora;
  }

  public String getEstadoEstablecimiento() {
    return estadoEstablecimiento;
  }

  public void setEstadoEstablecimiento(String estadoEstablecimiento) {
    this.estadoEstablecimiento = estadoEstablecimiento;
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

  public String getContenidoQr() {
    return contenidoQr;
  }

  public void setContenidoQr(String contenidoQr) {
    this.contenidoQr = contenidoQr;
  }
}
