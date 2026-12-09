package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;

/**
 * Respuesta de consultarCliente: los datos del titular y de su cuenta.
 */
public class ConsultaClienteResponseDTO extends ResponseDTO {
  private ClienteDTO cliente;
  private CuentaDTO cuenta;

  public ConsultaClienteResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public ClienteDTO getCliente() {
    return cliente;
  }

  public void setCliente(ClienteDTO cliente) {
    this.cliente = cliente;
  }

  public CuentaDTO getCuenta() {
    return cuenta;
  }

  public void setCuenta(CuentaDTO cuenta) {
    this.cuenta = cuenta;
  }
}
