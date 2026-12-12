package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.interfaces.ConversionRepository;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

// revisado y aprobado por Marcos Escobar
public class ConversionImplRepository implements ConversionRepository {
  // La fecha de registro es la del servidor de la aplicación (RDS trabaja en UTC).
  @Override
  public void registrarConversion(Connection connection, Conversion c) throws Exception {
    String sql = """
      INSERT INTO CONVERSIONES(
        ID_MOVIMIENTO,
        MONEDA_ORIGEN,
        MONEDA_DESTINO,
        TASA_CAMBIO,
        IMPORTE_ORIGEN,
        IMPORTE_CONVERTIDO,
        FECHA_TASA,
        PROVEEDOR,
        FECHA_REGISTRO)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setInt(1, c.getIdMovimiento());
      statement.setString(2, c.getMonedaOrigen());
      statement.setString(3, c.getMonedaDestino());
      statement.setBigDecimal(4, c.getTasa());
      statement.setBigDecimal(5, c.getImporteOrigen());
      statement.setBigDecimal(6, c.getImporteConvertido());
      statement.setDate(7, Date.valueOf(c.getFechaTasa()));
      statement.setString(8, c.getProveedor());
      statement.setTimestamp(9, Timestamp.valueOf(LocalDateTime.now()));

      if (statement.executeUpdate() == 0)
        throw new Exception("No se pudo registrar la conversión");
    }
  }
}
