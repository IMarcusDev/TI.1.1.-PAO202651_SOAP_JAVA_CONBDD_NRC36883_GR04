package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.interfaces.AgenciaRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class AgenciaImplRepository implements AgenciaRepository {
  private static final String COLUMNAS = """
      a.ID_AGENCIA,
      a.CODIGO,
      a.NOMBRE,
      a.DIRECCION,
      a.CIUDAD,
      a.PROVINCIA,
      a.TELEFONO,
      a.CORREO,
      a.LATITUD,
      a.LONGITUD,
      a.HORARIO,
      a.SERVICIOS,
      a.ESTADO,
      a.ID_EMPLEADO_REGISTRO,
      a.FECHA_REGISTRO
    """;

  @Override
  public boolean existeCodigo(Connection connection, String codigo) throws Exception {
    try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM AGENCIAS WHERE CODIGO = ?")) {
      statement.setString(1, codigo);

      try (ResultSet result = statement.executeQuery()) {
        return result.next();
      }
    }
  }

  @Override
  public Agencia registerAgencia(Connection connection, Agencia a) throws Exception {
    String sql = """
      INSERT INTO AGENCIAS(
        CODIGO,
        NOMBRE,
        DIRECCION,
        CIUDAD,
        PROVINCIA,
        TELEFONO,
        CORREO,
        LATITUD,
        LONGITUD,
        HORARIO,
        SERVICIOS,
        ESTADO,
        ID_EMPLEADO_REGISTRO,
        FECHA_REGISTRO)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, a.codigo());
      statement.setString(2, a.nombre());
      statement.setString(3, a.direccion());
      statement.setString(4, a.ciudad());
      statement.setString(5, a.provincia());
      statement.setString(6, a.telefono());
      statement.setString(7, a.correo());
      statement.setBigDecimal(8, a.latitud());
      statement.setBigDecimal(9, a.longitud());
      statement.setString(10, a.horario());
      statement.setString(11, a.servicios());
      statement.setString(12, a.estado());
      statement.setString(13, a.empleadoRegistro());
      statement.setTimestamp(14, Timestamp.valueOf(a.fechaRegistro()));
      statement.executeUpdate();

      int id;
      try (ResultSet result = statement.getGeneratedKeys()) {
        if (!result.next())
          throw new Exception("No se obtuvo el ID generado");
        id = result.getInt(1);
      }

      return new Agencia(
        id, a.codigo(), a.nombre(), a.direccion(), a.ciudad(), a.provincia(), a.telefono(), a.correo(),
        a.latitud(), a.longitud(), a.horario(), a.servicios(), a.estado(), a.empleadoRegistro(), a.fechaRegistro()
      );
    }
  }

  @Override
  public List<Agencia> getAgencias(String estado) throws Exception {
    String sql = "SELECT " + COLUMNAS + " FROM AGENCIAS a"
      + (estado == null ? "" : " WHERE a.ESTADO = ?")
      + " ORDER BY a.CODIGO";

    List<Agencia> agencias = new ArrayList<>();

    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      if (estado != null)
        statement.setString(1, estado);

      try (ResultSet result = statement.executeQuery()) {
        while (result.next())
          agencias.add(leer(result));
      }
    }

    return agencias;
  }

  @Override
  public Agencia getAgenciaParaActualizar(Connection connection, String codigo) throws Exception {
    String sql = "SELECT " + COLUMNAS + " FROM AGENCIAS a WHERE a.CODIGO = ? FOR UPDATE";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, codigo);

      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? leer(result) : null;
      }
    }
  }

  @Override
  public void actualizarEstado(Connection connection, int id, String estado) throws Exception {
    try (PreparedStatement statement = connection.prepareStatement(
      "UPDATE AGENCIAS SET ESTADO = ? WHERE ID_AGENCIA = ?"
    )) {
      statement.setString(1, estado);
      statement.setInt(2, id);
      statement.executeUpdate();
    }
  }

  private static Agencia leer(ResultSet result) throws Exception {
    return new Agencia(
      result.getInt("ID_AGENCIA"),
      result.getString("CODIGO"),
      result.getString("NOMBRE"),
      result.getString("DIRECCION"),
      result.getString("CIUDAD"),
      result.getString("PROVINCIA"),
      result.getString("TELEFONO"),
      result.getString("CORREO"),
      result.getBigDecimal("LATITUD"),
      result.getBigDecimal("LONGITUD"),
      result.getString("HORARIO"),
      result.getString("SERVICIOS"),
      result.getString("ESTADO"),
      result.getString("ID_EMPLEADO_REGISTRO"),
      EstablecimientoImplRepository.fecha(result.getTimestamp("FECHA_REGISTRO"))
    );
  }
}
