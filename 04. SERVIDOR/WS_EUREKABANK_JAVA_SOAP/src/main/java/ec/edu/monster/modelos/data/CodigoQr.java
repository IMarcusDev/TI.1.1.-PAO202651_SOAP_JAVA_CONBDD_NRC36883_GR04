package ec.edu.monster.modelos.data;

import java.time.LocalDateTime;

/**
 * Código QR estático de un establecimiento (tabla CODIGOS_QR). El token es un UUID
 * que por sí solo no autoriza ningún pago. fechaExpiracion null = no expira.
 */
public record CodigoQr(
  int id,
  int idEstablecimiento,
  String token,
  String estado,
  LocalDateTime fechaCreacion,
  LocalDateTime fechaExpiracion
) {
}
