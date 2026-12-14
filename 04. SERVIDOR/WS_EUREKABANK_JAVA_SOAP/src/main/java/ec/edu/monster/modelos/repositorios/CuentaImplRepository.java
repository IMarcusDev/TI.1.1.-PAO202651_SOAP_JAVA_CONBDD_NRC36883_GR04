/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Perfil;
import ec.edu.monster.modelos.interfaces.CuentaRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 *
 * @author Mateo Sosa
 */
public class CuentaImplRepository implements CuentaRepository {

  //revisado y aprovado por Marcos Escobar
  // revisado y aprobado por Marcos Escobar: también lee la moneda de la cuenta.
  @Override
  public Cuenta getCuenta(String id) throws Exception {
    String sql = """
      SELECT
        c.ID_CUENTA,
        c.SALDO_CUENTA,
        c.ESTADO_CUENTA,
        c.MONEDA_CUENTA
      FROM CUENTAS c
      WHERE c.ID_CUENTA = ?;
    """;

    try (
      Connection connection = DBConfig.getConnection();
      PreparedStatement statement = connection.prepareStatement(sql)
    ) {
      statement.setString(1, id);

      try (ResultSet result = statement.executeQuery()) {
        if (!result.next()) {
          throw new Exception("Cuenta no encontrada");
        }

        return new Cuenta(
          result.getString("ID_CUENTA"),
          result.getDouble("SALDO_CUENTA"),
          result.getString("ESTADO_CUENTA"),
          result.getString("MONEDA_CUENTA")
        );
      }
    }
  }

  //revisado y aprovado por Marcos Escobar
  // revisado y aprobado por Marcos Escobar: también lee la moneda de la cuenta.
  @Override
  public Cuenta getCuentaParaActualizar(Connection connection, String id) throws Exception {
    String sql = """
      SELECT
        c.ID_CUENTA,
        c.SALDO_CUENTA,
        c.ESTADO_CUENTA,
        c.MONEDA_CUENTA
      FROM CUENTAS c
      WHERE c.ID_CUENTA = ?
      FOR UPDATE;
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, id);

      try (ResultSet result = statement.executeQuery()) {
        if (!result.next())
          return null;

        return new Cuenta(
          result.getString("ID_CUENTA"),
          result.getDouble("SALDO_CUENTA"),
          result.getString("ESTADO_CUENTA"),
          result.getString("MONEDA_CUENTA")
        );
      }
    }
  }

  // revisado y aprobado por Marcos Escobar
  // Usa la conexión de la transacción en curso; no abre una propia. El saldo se calcula en
  // double y se guarda redondeado a dos decimales en la columna DECIMAL(15,2).
  @Override
  public Cuenta updateCuenta(Connection connection, Cuenta c) throws Exception {
    String sql = """
      UPDATE CUENTAS
      SET SALDO_CUENTA = ?
      WHERE ID_CUENTA = ?
    """;

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setBigDecimal(1, java.math.BigDecimal.valueOf(c.getSaldo()).setScale(2, java.math.RoundingMode.HALF_UP));
      statement.setString(2, c.getId());

      int rowsAffected = statement.executeUpdate();

      if (rowsAffected == 0)
        throw new Exception("Cuenta no encontrada");

      return c;
    }
  }
}
