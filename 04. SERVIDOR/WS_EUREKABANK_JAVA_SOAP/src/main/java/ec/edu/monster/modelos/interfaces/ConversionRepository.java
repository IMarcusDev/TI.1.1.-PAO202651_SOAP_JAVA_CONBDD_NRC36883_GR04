package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Conversion;
import java.sql.Connection;

// revisado y aprobado por Marcos Escobar
public interface ConversionRepository {
  // Usa la conexión de la transacción de la transferencia.
  public abstract void registrarConversion(Connection connection, Conversion c) throws Exception;
}
