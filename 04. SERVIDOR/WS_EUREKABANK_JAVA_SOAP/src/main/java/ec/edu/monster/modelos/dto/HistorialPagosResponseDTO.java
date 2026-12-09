package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.util.ArrayList;
import java.util.List;

/**
 * Respuesta de historialPagos: del pago más reciente al más antiguo.
 */
public class HistorialPagosResponseDTO extends ResponseDTO {
  private List<PagoDTO> pagos = new ArrayList<>();

  public HistorialPagosResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public List<PagoDTO> getPagos() {
    return pagos;
  }

  public void setPagos(List<PagoDTO> pagos) {
    this.pagos = pagos;
  }
}
