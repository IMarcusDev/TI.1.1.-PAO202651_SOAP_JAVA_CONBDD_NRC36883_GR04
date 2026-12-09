package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Public data of an ACTIVA agency shown on the map (no id, state, employee or dates).
 * Built by AgenciaService and written as JSON by ApiAgenciasController.
 */
public record AgenciaPublica(
    String codigo,
    String nombre,
    String direccion,
    String ciudad,
    String provincia,
    String telefono,
    String correo,
    String horario,
    String servicios,
    BigDecimal latitud,
    BigDecimal longitud) {

  private static final BigDecimal LATITUD_MAXIMA = new BigDecimal("90");
  private static final BigDecimal LONGITUD_MAXIMA = new BigDecimal("180");

  /** Same rule as the server: both present, within range and not 0, 0 (MAP12). */
  public boolean tieneCoordenadasValidas() {
    if (latitud == null || longitud == null) {
      return false;
    }
    if (latitud.abs().compareTo(LATITUD_MAXIMA) > 0 || longitud.abs().compareTo(LONGITUD_MAXIMA) > 0) {
      return false;
    }
    return latitud.signum() != 0 || longitud.signum() != 0;
  }
}
