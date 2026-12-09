package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.interfaces.PagoRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PagoImplRepository implements PagoRepository {
  // Pago con el nombre, RUC y cuenta receptora de su establecimiento.
  private static final String CONSULTA = """
      SELECT
        p.ID_PAGO,
        p.REFERENCIA,
        p.ID_CUENTA_ORIGEN,
        p.ID_ESTABLECIMIENTO,
        e.NOMBRE,
        e.RUC,
        e.ID_CUENTA_RECEPTORA,
        p.ID_QR,
        p.IMPORTE,
        p.MONEDA,
        p.ESTADO,
        p.CLAVE_IDEMPOTENCIA,
        p.ID_MOVIMIENTO,
        p.FECHA_PAGO,
        p.ANULADO_POR,
        p.MOTIVO_ANULACION,
        p.FECHA_ANULACION,
        p.ID_MOVIMIENTO_ANULACION
      FROM PAGOS p
      JOIN ESTABLECIMIENTOS e ON e.ID_ESTABLECIMIENTO = p.ID_ESTABLECIMIENTO
    """;

  @Override
  public Pago getPagoPorClave(String claveIdempotencia) throws Exception {
    return buscarUno(CONSULTA + " WHERE p.CLAVE_IDEMPOTENCIA = ?", claveIdempotencia);
  }

  @Override
  public Pago getPagoPorReferencia(String referencia) throws Exception {
    return buscarUno(CONSULTA + " WHERE p.REFERENCIA = ?", referencia);
  }

  @Override
  public Pago getPagoParaActualizar(Connection connection, String referencia) throws Exception {
    // Lock only the PAGOS row: locking the joined ESTABLECIMIENTOS row too would deadlock
    // with a concurrent payment whose INSERT checks that row's foreign key.
    try (PreparedStatement lock = connection.prepareStatement(
      "SELECT ID_PAGO FROM PAGOS WHERE REFERENCIA = ? FOR UPDATE"
    )) {
      lock.setString(1, referencia);
      try (ResultSet locked = lock.executeQuery()) {
        if (!locked.next())
          return null;
      }
    }

    try (PreparedStatement statement = connection.prepareStatement(
      CONSULTA + " WHERE p.REFERENCIA = ?"
    )) {
      statement.setString(1, referencia);

      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? leer(result) : null;
      }
    }
  }

  @Override
  public Pago registerPago(Connection connection, Pago p) throws Exception {
    String sql = """
      INSERT INTO PAGOS(
        REFERENCIA,
        ID_CUENTA_ORIGEN,
        ID_ESTABLECIMIENTO,
        ID_QR,
        IMPORTE,
        MONEDA,
        ESTADO,
        CLAVE_IDEMPOTENCIA,
        ID_MOVIMIENTO,
        FECHA_PAGO)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, p.referencia());
      statement.setString(2, p.cuentaOrigen());
      statement.setInt(3, p.idEstablecimiento());
      statement.setInt(4, p.idQr());
      statement.setBigDecimal(5, p.importe());
      statement.setString(6, p.moneda());
      statement.setString(7, p.estado());
      statement.setString(8, p.claveIdempotencia());
      statement.setInt(9, p.idMovimiento());
      statement.setTimestamp(10, Timestamp.valueOf(p.fechaPago()));
      statement.executeUpdate();

      try (ResultSet result = statement.getGeneratedKeys()) {
        if (!result.next())
          throw new Exception("No se obtuvo el ID generado");

        return new Pago(
          result.getInt(1), p.referencia(), p.cuentaOrigen(), p.idEstablecimiento(), p.comercio(), p.ruc(),
          p.cuentaReceptora(), p.idQr(), p.importe(), p.moneda(), p.estado(), p.claveIdempotencia(),
          p.idMovimiento(), p.fechaPago(), p.anuladoPor(), p.motivoAnulacion(), p.fechaAnulacion(),
          p.idMovimientoAnulacion()
        );
      }
    }
  }

  @Override
  public void anularPago(
    Connection connection, int idPago, String anuladoPor, String motivo, LocalDateTime fecha, int idMovimientoAnulacion
  ) throws Exception {
    String sql = """
      UPDATE PAGOS
      SET ESTADO = 'ANULADO',
        ANULADO_POR = ?,
        MOTIVO_ANULACION = ?,
        FECHA_ANULACION = ?,
        ID_MOVIMIENTO_ANULACION = ?
      WHERE ID_PAGO = ? AND ESTADO = 'PAGADO'
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, anuladoPor);
      statement.setString(2, motivo);
      statement.setTimestamp(3, Timestamp.valueOf(fecha));
      statement.setInt(4, idMovimientoAnulacion);
      statement.setInt(5, idPago);

      if (statement.executeUpdate() == 0)
        throw new Exception("No se pudo anular el pago");
    }
  }

  @Override
  public List<Pago> getPagos(String cuenta, int limite) throws Exception {
    String sql = CONSULTA
      + (cuenta == null ? "" : " WHERE p.ID_CUENTA_ORIGEN = ?")
      + " ORDER BY p.FECHA_PAGO DESC, p.ID_PAGO DESC LIMIT ?";

    List<Pago> pagos = new ArrayList<>();

    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      int i = 1;
      if (cuenta != null)
        statement.setString(i++, cuenta);
      statement.setInt(i, limite);

      try (ResultSet result = statement.executeQuery()) {
        while (result.next())
          pagos.add(leer(result));
      }
    }

    return pagos;
  }

  private static Pago buscarUno(String sql, String valor) throws Exception {
    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      statement.setString(1, valor);

      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? leer(result) : null;
      }
    }
  }

  private static Pago leer(ResultSet result) throws Exception {
    int idAnulacion = result.getInt("ID_MOVIMIENTO_ANULACION");
    Integer movimientoAnulacion = result.wasNull() ? null : idAnulacion;

    return new Pago(
      result.getInt("ID_PAGO"),
      result.getString("REFERENCIA"),
      result.getString("ID_CUENTA_ORIGEN"),
      result.getInt("ID_ESTABLECIMIENTO"),
      result.getString("NOMBRE"),
      result.getString("RUC"),
      result.getString("ID_CUENTA_RECEPTORA"),
      result.getInt("ID_QR"),
      result.getBigDecimal("IMPORTE"),
      result.getString("MONEDA"),
      result.getString("ESTADO"),
      result.getString("CLAVE_IDEMPOTENCIA"),
      result.getInt("ID_MOVIMIENTO"),
      EstablecimientoImplRepository.fecha(result.getTimestamp("FECHA_PAGO")),
      result.getString("ANULADO_POR"),
      result.getString("MOTIVO_ANULACION"),
      EstablecimientoImplRepository.fecha(result.getTimestamp("FECHA_ANULACION")),
      movimientoAnulacion
    );
  }
}
