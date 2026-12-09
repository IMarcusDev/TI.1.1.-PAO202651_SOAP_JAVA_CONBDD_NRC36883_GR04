package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Agencia;
import java.sql.Connection;
import java.util.List;

/**
 * Agencias del banco. Los métodos con Connection usan la conexión (y la transacción)
 * de quien llama.
 */
public interface AgenciaRepository {
  public abstract boolean existeCodigo(Connection connection, String codigo) throws Exception;
  // Devuelve la agencia con el ID generado.
  public abstract Agencia registerAgencia(Connection connection, Agencia a) throws Exception;
  // Agencias del estado indicado (todas si es null), ordenadas por código.
  public abstract List<Agencia> getAgencias(String estado) throws Exception;
  // Bloquea la fila hasta el fin de la transacción. Devuelve null si el código no existe.
  public abstract Agencia getAgenciaParaActualizar(Connection connection, String codigo) throws Exception;
  public abstract void actualizarEstado(Connection connection, int id, String estado) throws Exception;
}
