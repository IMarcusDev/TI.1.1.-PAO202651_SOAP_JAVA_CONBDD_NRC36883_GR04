package ec.edu.monster.modelos.data;

import java.time.LocalDateTime;

/**
 * Comercio que recibe pagos con QR (tabla ESTABLECIMIENTOS). La cuenta receptora
 * es una cuenta existente y nunca se envía a quien paga. tokenQr es el token del
 * QR activo del establecimiento (puede ser null si no se consultó o no tiene).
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
  LocalDateTime fechaRegistro,
  String tokenQr
) {
}
