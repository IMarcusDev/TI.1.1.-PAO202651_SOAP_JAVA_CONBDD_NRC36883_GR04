package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.pagoqr.EstadosEnum;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Answer of "historialPagos": QR payments already formatted for the view, newest first.
 * Built by PagoQrService; getters for EL (it does not resolve record accessors).
 */
public record HistorialPagos(EstadosEnum estado, String mensaje, List<Pago> pagos) {

  public HistorialPagos {
    pagos = pagos == null ? List.of() : recientesPrimero(pagos);
  }

  /**
   * Newest first, like HistorialCuenta: the movement number is the server's global ID, so the
   * largest one is the newest; numbers that cannot be read go last, in reverse arrival order.
   */
  private static List<Pago> recientesPrimero(List<Pago> pagos) {
    List<Pago> copia = new ArrayList<>(pagos);
    Collections.reverse(copia);
    copia.sort(Comparator.comparingLong(HistorialPagos::numeroDe).reversed());
    return List.copyOf(copia);
  }

  private static long numeroDe(Pago pago) {
    try {
      return Long.parseLong(pago.numeroMovimiento().trim());
    } catch (RuntimeException e) {
      return Long.MIN_VALUE;
    }
  }

  /** Failed query (server error or connection problem): no rows. */
  public static HistorialPagos error(EstadosEnum estado, String mensaje) {
    return new HistorialPagos(estado, mensaje, List.of());
  }

  public List<Pago> getPagos() {
    return pagos;
  }

  public boolean isSinPagos() {
    return pagos.isEmpty();
  }
}
