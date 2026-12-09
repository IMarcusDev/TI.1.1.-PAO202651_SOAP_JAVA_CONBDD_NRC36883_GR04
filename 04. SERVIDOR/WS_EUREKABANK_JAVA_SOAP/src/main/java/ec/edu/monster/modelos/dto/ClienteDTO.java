package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Cliente;

/**
 * Datos personales del titular que devuelve consultarCliente.
 */
public class ClienteDTO {
  private String nombre;
  private String apellido;
  private String dni;
  private String direccion;
  private String estadoCliente;

  public ClienteDTO() {
  }

  public static ClienteDTO desde(Cliente c) {
    ClienteDTO dto = new ClienteDTO();
    dto.nombre = c.nombre();
    dto.apellido = c.apellido();
    dto.dni = c.dni();
    dto.direccion = c.direccion();
    dto.estadoCliente = c.estado();
    return dto;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getApellido() {
    return apellido;
  }

  public void setApellido(String apellido) {
    this.apellido = apellido;
  }

  public String getDni() {
    return dni;
  }

  public void setDni(String dni) {
    this.dni = dni;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public String getEstadoCliente() {
    return estadoCliente;
  }

  public void setEstadoCliente(String estadoCliente) {
    this.estadoCliente = estadoCliente;
  }
}
