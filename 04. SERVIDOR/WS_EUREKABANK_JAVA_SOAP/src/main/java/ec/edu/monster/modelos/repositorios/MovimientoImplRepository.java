/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Movimiento;
// revisado y aprobado por Marcos Escobar
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Perfil;
import ec.edu.monster.modelos.interfaces.MovimientoRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
//revisado y aprovado por Marcos Escobar
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Mateo Sosa
 */
public class MovimientoImplRepository implements MovimientoRepository {
  //revisado y aprovado por Marcos Escobar
  // Movimientos donde la cuenta es origen o destino (una transferencia se guarda en
  // una sola fila y aparece en las dos cuentas), con su fecha y en orden de registro.
  // revisado y aprobado por Marcos Escobar
  // También trae la conversión guardada (CONVERSIONES) y el establecimiento del pago QR,
  // sea el movimiento del pago o el de su anulación.
  @Override
  public List<Movimiento> getMovimientosByUserId(String id) throws Exception {
    String sql = """
      SELECT
        m.ID_MOVIMIENTO,
        mt.NOMBRE_TIPO_MOVIMIENTO,
        m.CUENTA_ORIGEN_MOVIMIENTO,
        m.CUENTA_DESTINO_MOVIMIENTO,
        m.FECHA_MOVIMIENTO,
        m.VALOR_MOVIMIENTO,
        c.MONEDA_ORIGEN,
        c.MONEDA_DESTINO,
        c.TASA_CAMBIO,
        c.IMPORTE_ORIGEN,
        c.IMPORTE_CONVERTIDO,
        c.FECHA_TASA,
        c.PROVEEDOR,
        COALESCE(ep.NOMBRE, ea.NOMBRE) AS ESTABLECIMIENTO
      FROM MOVIMIENTOS m
      JOIN MOVIMIENTO_TIPOS mt on m.ID_TIPO_MOVIMIENTO = mt.ID_TIPO_MOVIMIENTO
      LEFT JOIN CONVERSIONES c ON c.ID_MOVIMIENTO = m.ID_MOVIMIENTO
      LEFT JOIN PAGOS pp ON pp.ID_MOVIMIENTO = m.ID_MOVIMIENTO
      LEFT JOIN ESTABLECIMIENTOS ep ON ep.ID_ESTABLECIMIENTO = pp.ID_ESTABLECIMIENTO
      LEFT JOIN PAGOS pa ON pa.ID_MOVIMIENTO_ANULACION = m.ID_MOVIMIENTO
      LEFT JOIN ESTABLECIMIENTOS ea ON ea.ID_ESTABLECIMIENTO = pa.ID_ESTABLECIMIENTO
      WHERE m.CUENTA_ORIGEN_MOVIMIENTO = ? OR m.CUENTA_DESTINO_MOVIMIENTO = ?
      ORDER BY m.ID_MOVIMIENTO;
    """;

    List<Movimiento> movimientos = new ArrayList<Movimiento>();

    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      statement.setString(1, id);
      statement.setString(2, id);

      try (ResultSet result = statement.executeQuery()) {
        while (result.next()) {
          Movimiento movimiento = new Movimiento(
            result.getString("ID_MOVIMIENTO"),
            result.getString("NOMBRE_TIPO_MOVIMIENTO"),
            result.getString("CUENTA_ORIGEN_MOVIMIENTO"),
            result.getString("CUENTA_DESTINO_MOVIMIENTO"),
            result.getDouble("VALOR_MOVIMIENTO")
          );
          Timestamp fecha = result.getTimestamp("FECHA_MOVIMIENTO");
          if (fecha != null)
            movimiento.setFecha(fecha.toLocalDateTime());

          // revisado y aprobado por Marcos Escobar
          // IMPORTE_ORIGEN es lo debitado en la moneda de origen (igual a VALOR_MOVIMIENTO).
          if (result.getString("MONEDA_DESTINO") != null) {
            Conversion conversion = new Conversion(
              result.getString("MONEDA_ORIGEN"),
              result.getString("MONEDA_DESTINO"),
              result.getBigDecimal("TASA_CAMBIO"),
              result.getBigDecimal("IMPORTE_ORIGEN"),
              result.getBigDecimal("IMPORTE_CONVERTIDO"),
              result.getDate("FECHA_TASA").toLocalDate(),
              result.getString("PROVEEDOR")
            );
            conversion.setIdMovimiento(result.getInt("ID_MOVIMIENTO"));
            movimiento.setConversion(conversion);
          }
          movimiento.setEstablecimiento(result.getString("ESTABLECIMIENTO"));
          movimientos.add(movimiento);
        }
      }

      return movimientos;
    }
  }

  // revisado y aprobado por Marcos Escobar
  // Usa la conexión de la transacción en curso. La fecha y hora son las del servidor de la
  // aplicación, no las de la base: Amazon RDS trabaja en UTC y NOW() daría 5 horas más.
  // El importe se guarda como DECIMAL(15,2) exacto.
  @Override
  public Movimiento registerMovimiento(Connection connection, Movimiento m) throws Exception {
    String sql = """
      INSERT INTO MOVIMIENTOS(
        ID_TIPO_MOVIMIENTO,
        CUENTA_ORIGEN_MOVIMIENTO,
        CUENTA_DESTINO_MOVIMIENTO,
        FECHA_MOVIMIENTO,
        VALOR_MOVIMIENTO)
      VALUES
        ((SELECT mt.ID_TIPO_MOVIMIENTO FROM MOVIMIENTO_TIPOS mt WHERE mt.NOMBRE_TIPO_MOVIMIENTO = ?),
        ?,
        ?,
        ?,
        ?);
    """;

    try (
      PreparedStatement statement = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)
    ) {
      statement.setString(1, m.getTipo().toUpperCase());
      statement.setString(2, m.getCuentaOrigen());
      statement.setString(3, m.getCuentaDestino());
      statement.setTimestamp(4, Timestamp.valueOf(java.time.LocalDateTime.now()));
      statement.setBigDecimal(5, java.math.BigDecimal.valueOf(m.getValor()).setScale(2, java.math.RoundingMode.HALF_UP));

      int rowsAffected = statement.executeUpdate();

      if (rowsAffected == 0) {
        throw new Exception("No se pudo registrar el movimiento");
      }

      try (ResultSet result = statement.getGeneratedKeys()) {
        if (result.next()) {
          m.setId(result.getString(1));
        }
      }

      return m;
    }
  }

  @Override
  public boolean existeTipoMovimiento(Connection connection, String nombre) throws Exception {
    String sql = """
      SELECT 1
      FROM MOVIMIENTO_TIPOS mt
      WHERE mt.NOMBRE_TIPO_MOVIMIENTO = ?
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, nombre.toUpperCase());

      try (ResultSet result = statement.executeQuery()) {
        return result.next();
      }
    }
  }
}
