package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;

public interface ClienteRepositorio {
    Resultado<ConsultaCliente> consultarCliente(String token, String cuenta);
}
