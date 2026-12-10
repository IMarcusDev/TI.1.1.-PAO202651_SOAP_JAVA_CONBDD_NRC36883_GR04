package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import java.math.BigDecimal;
import java.util.List;

public interface AgenciaRepositorio {
    /** Pública, sin token (S19): solo agencias activas con coordenadas válidas. */
    Resultado<List<Agencia>> listarAgenciasActivas();

    Resultado<List<Agencia>> listarAgencias(String token);

    Resultado<Agencia> registrarAgencia(String token, Agencia agencia);

    Resultado<Agencia> cambiarEstadoAgencia(String token, String codigo, String estado);
}
