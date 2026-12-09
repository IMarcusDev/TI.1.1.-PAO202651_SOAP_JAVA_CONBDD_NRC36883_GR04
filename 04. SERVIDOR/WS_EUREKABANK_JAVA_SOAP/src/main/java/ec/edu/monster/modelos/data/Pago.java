package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pago con QR (tabla PAGOS) con el nombre y RUC del comercio y su cuenta receptora
 * (esta última solo se usa en el servidor, no se envía en los comprobantes).
 */
public record Pago(
  int id,
  String referencia,
  String cuentaOrigen,
  int idEstablecimiento,
  String comercio,
  String ruc,
  String cuentaReceptora,
  int idQr,
  BigDecimal importe,
  String moneda,
  String estado,
  String claveIdempotencia,
  int idMovimiento,
  LocalDateTime fechaPago,
  String anuladoPor,
  String motivoAnulacion,
  LocalDateTime fechaAnulacion,
  Integer idMovimientoAnulacion
) {
  public static final String PAGADO = "PAGADO";
  public static final String ANULADO = "ANULADO";
}
