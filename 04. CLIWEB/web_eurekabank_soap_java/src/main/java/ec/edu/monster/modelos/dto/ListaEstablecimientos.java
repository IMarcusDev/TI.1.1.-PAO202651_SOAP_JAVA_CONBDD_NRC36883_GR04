package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.pagoqr.EstadosEnum;
import java.util.List;

/**
 * Answer of "listarEstablecimientos": the registered merchants, built by PagoQrService.
 * Getters for EL (it does not resolve record accessors).
 */
public record ListaEstablecimientos(
    EstadosEnum estado, String mensaje, List<Establecimiento> establecimientos) {

  public ListaEstablecimientos {
    establecimientos = establecimientos == null ? List.of() : List.copyOf(establecimientos);
  }

  /** Failed query (server error or connection problem): no rows. */
  public static ListaEstablecimientos error(EstadosEnum estado, String mensaje) {
    return new ListaEstablecimientos(estado, mensaje, List.of());
  }

  public List<Establecimiento> getEstablecimientos() {
    return establecimientos;
  }

  public boolean isSinEstablecimientos() {
    return establecimientos.isEmpty();
  }
}
