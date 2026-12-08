package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.movimiento.EstadosEnum;

/**
 * Answer of "Mi cuenta": personal data of the account holder and their account (one per
 * client). Built by MovimientoService from the generated SOAP DTOs.
 * cuenta.jsp reads it through EL, which (Jakarta EE 10) does not resolve record
 * accessors: every property the view uses has a JavaBean getter.
 */
public record DatosCliente(
    EstadosEnum estado,
    String mensaje,
    ClienteConsultado cliente,
    HistorialCuenta.CuentaConsultada cuenta) {

  /** Failed query (server error or connection problem): no client, no account. */
  public static DatosCliente error(EstadosEnum estado, String mensaje) {
    return new DatosCliente(estado, mensaje, null, null);
  }

  public ClienteConsultado getCliente() {
    return cliente;
  }

  public HistorialCuenta.CuentaConsultada getCuenta() {
    return cuenta;
  }

  /** Personal data of the account holder. */
  public record ClienteConsultado(
      String nombre, String apellido, String dni, String direccion, String estado) {

    public String getNombre() {
      return nombre;
    }

    public String getApellido() {
      return apellido;
    }

    public String getDni() {
      return dni;
    }

    public String getDireccion() {
      return direccion;
    }

    public String getEstado() {
      return estado;
    }
  }
}
