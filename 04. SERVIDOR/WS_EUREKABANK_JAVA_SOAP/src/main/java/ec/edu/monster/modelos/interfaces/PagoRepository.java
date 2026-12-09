package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Pago;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Pagos con QR. Los métodos que devuelven un pago devuelven null si no existe.
 */
public interface PagoRepository {
  public abstract Pago getPagoPorClave(String claveIdempotencia) throws Exception;
  public abstract Pago getPagoPorReferencia(String referencia) throws Exception;
  // Lee el pago y bloquea su fila hasta que termine la transacción de la conexión.
  public abstract Pago getPagoParaActualizar(Connection connection, String referencia) throws Exception;
  // Devuelve el pago con el ID generado.
  public abstract Pago registerPago(Connection connection, Pago p) throws Exception;
  // Marca como ANULADO un pago PAGADO; falla si el pago ya no está PAGADO.
  public abstract void anularPago(
    Connection connection, int idPago, String anuladoPor, String motivo, LocalDateTime fecha, int idMovimientoAnulacion
  ) throws Exception;
  // Pagos de una cuenta de origen (o de todas si cuenta es null), del más reciente al más antiguo.
  public abstract List<Pago> getPagos(String cuenta, int limite) throws Exception;
}
