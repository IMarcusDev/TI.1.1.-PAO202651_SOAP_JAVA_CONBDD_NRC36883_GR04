package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.interfaces.EstablecimientoRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EstablecimientoImplRepository implements EstablecimientoRepository {
  private static final String COLUMNAS = """
      e.ID_ESTABLECIMIENTO,
      e.NOMBRE,
      e.RUC,
      e.DIRECCION,
      e.TELEFONO,
      e.CORREO,
      e.ID_CUENTA_RECEPTORA,
      e.ESTADO,
      e.ID_EMPLEADO_REGISTRO,
      e.FECHA_REGISTRO
    """;

  @Override
  public boolean existeRuc(Connection connection, String ruc) throws Exception {
    return existe(connection, "SELECT 1 FROM ESTABLECIMIENTOS WHERE RUC = ?", ruc);
  }

  @Override
  public boolean existeCuentaReceptora(Connection connection, String cuenta) throws Exception {
    return existe(connection, "SELECT 1 FROM ESTABLECIMIENTOS WHERE ID_CUENTA_RECEPTORA = ?", cuenta);
  }

  @Override
  public Establecimiento registerEstablecimiento(Connection connection, Establecimiento e) throws Exception {
    String sql = """
      INSERT INTO ESTABLECIMIENTOS(
        NOMBRE,
        RUC,
        DIRECCION,
        TELEFONO,
        CORREO,
        ID_CUENTA_RECEPTORA,
        ESTADO,
        ID_EMPLEADO_REGISTRO,
        FECHA_REGISTRO)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, e.nombre());
      statement.setString(2, e.ruc());
      statement.setString(3, e.direccion());
      statement.setString(4, e.telefono());
      statement.setString(5, e.correo());
      statement.setString(6, e.cuentaReceptora());
      statement.setString(7, e.estado());
      statement.setString(8, e.empleadoRegistro());
      statement.setTimestamp(9, Timestamp.valueOf(e.fechaRegistro()));
      statement.executeUpdate();

      return new Establecimiento(
        idGenerado(statement), e.nombre(), e.ruc(), e.direccion(), e.telefono(), e.correo(),
        e.cuentaReceptora(), e.estado(), e.empleadoRegistro(), e.fechaRegistro(), e.tokenQr()
      );
    }
  }

  @Override
  public CodigoQr registerCodigoQr(Connection connection, CodigoQr qr) throws Exception {
    String sql = """
      INSERT INTO CODIGOS_QR(
        ID_ESTABLECIMIENTO,
        TOKEN,
        ESTADO,
        FECHA_CREACION,
        FECHA_EXPIRACION)
      VALUES (?, ?, ?, ?, ?)
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setInt(1, qr.idEstablecimiento());
      statement.setString(2, qr.token());
      statement.setString(3, qr.estado());
      statement.setTimestamp(4, Timestamp.valueOf(qr.fechaCreacion()));
      statement.setTimestamp(5, qr.fechaExpiracion() == null ? null : Timestamp.valueOf(qr.fechaExpiracion()));
      statement.executeUpdate();

      return new CodigoQr(
        idGenerado(statement), qr.idEstablecimiento(), qr.token(), qr.estado(), qr.fechaCreacion(),
        qr.fechaExpiracion()
      );
    }
  }

  @Override
  public CodigoQr getCodigoQrPorToken(Connection connection, String token) throws Exception {
    String sql = """
      SELECT
        q.ID_QR,
        q.ID_ESTABLECIMIENTO,
        q.TOKEN,
        q.ESTADO,
        q.FECHA_CREACION,
        q.FECHA_EXPIRACION
      FROM CODIGOS_QR q
      WHERE q.TOKEN = ?
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, token);

      try (ResultSet result = statement.executeQuery()) {
        if (!result.next())
          return null;

        return new CodigoQr(
          result.getInt("ID_QR"),
          result.getInt("ID_ESTABLECIMIENTO"),
          result.getString("TOKEN"),
          result.getString("ESTADO"),
          fecha(result.getTimestamp("FECHA_CREACION")),
          fecha(result.getTimestamp("FECHA_EXPIRACION"))
        );
      }
    }
  }

  @Override
  public Establecimiento getEstablecimiento(Connection connection, int id) throws Exception {
    String sql = "SELECT " + COLUMNAS + ", NULL AS TOKEN_QR FROM ESTABLECIMIENTOS e WHERE e.ID_ESTABLECIMIENTO = ?";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setInt(1, id);

      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? leer(result) : null;
      }
    }
  }

  // revisado y aprobado por Marcos Escobar
  // La vigencia del QR se compara con la hora del servidor de la aplicación (RDS está en UTC).
  @Override
  public List<Establecimiento> getEstablecimientos() throws Exception {
    String sql = "SELECT " + COLUMNAS + """
      ,
        (SELECT q.TOKEN
         FROM CODIGOS_QR q
         WHERE q.ID_ESTABLECIMIENTO = e.ID_ESTABLECIMIENTO
           AND q.ESTADO = 'ACTIVO'
           AND (q.FECHA_EXPIRACION IS NULL OR q.FECHA_EXPIRACION > ?)
         ORDER BY q.ID_QR DESC
         LIMIT 1) AS TOKEN_QR
      FROM ESTABLECIMIENTOS e
      ORDER BY e.NOMBRE
    """;

    List<Establecimiento> establecimientos = new ArrayList<>();

    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      statement.setTimestamp(1, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
      try (ResultSet result = statement.executeQuery()) {
        while (result.next())
          establecimientos.add(leer(result));
      }
    }

    return establecimientos;
  }

  private static boolean existe(Connection connection, String sql, String valor) throws Exception {
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, valor);

      try (ResultSet result = statement.executeQuery()) {
        return result.next();
      }
    }
  }

  private static int idGenerado(PreparedStatement statement) throws Exception {
    try (ResultSet result = statement.getGeneratedKeys()) {
      if (!result.next())
        throw new Exception("No se obtuvo el ID generado");
      return result.getInt(1);
    }
  }

  private static Establecimiento leer(ResultSet result) throws Exception {
    return new Establecimiento(
      result.getInt("ID_ESTABLECIMIENTO"),
      result.getString("NOMBRE"),
      result.getString("RUC"),
      result.getString("DIRECCION"),
      result.getString("TELEFONO"),
      result.getString("CORREO"),
      result.getString("ID_CUENTA_RECEPTORA"),
      result.getString("ESTADO"),
      result.getString("ID_EMPLEADO_REGISTRO"),
      fecha(result.getTimestamp("FECHA_REGISTRO")),
      result.getString("TOKEN_QR")
    );
  }

  static LocalDateTime fecha(Timestamp t) {
    return t == null ? null : t.toLocalDateTime();
  }
}
