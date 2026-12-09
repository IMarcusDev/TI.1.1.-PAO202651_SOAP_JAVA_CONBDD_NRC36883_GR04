package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Establecimiento;
import java.sql.Connection;
import java.util.List;

/**
 * Establecimientos y sus códigos QR. Los métodos con Connection usan la conexión
 * (y la transacción) de quien llama.
 */
public interface EstablecimientoRepository {
  public abstract boolean existeRuc(Connection connection, String ruc) throws Exception;
  public abstract boolean existeCuentaReceptora(Connection connection, String cuenta) throws Exception;
  // Devuelve el establecimiento con el ID generado.
  public abstract Establecimiento registerEstablecimiento(Connection connection, Establecimiento e) throws Exception;
  // Devuelve el código QR con el ID generado.
  public abstract CodigoQr registerCodigoQr(Connection connection, CodigoQr qr) throws Exception;
  // Devuelve null si el token no existe.
  public abstract CodigoQr getCodigoQrPorToken(Connection connection, String token) throws Exception;
  // Devuelve null si el establecimiento no existe.
  public abstract Establecimiento getEstablecimiento(Connection connection, int id) throws Exception;
  // Todos los establecimientos con el token de su QR activo más reciente.
  public abstract List<Establecimiento> getEstablecimientos() throws Exception;
}
