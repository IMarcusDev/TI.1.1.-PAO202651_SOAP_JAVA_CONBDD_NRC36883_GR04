package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.servicios.SesionServicio;

/**
 * RF02-RF04: datos del cliente, su cuenta y su saldo. El cliente consulta siempre la cuenta de su
 * sesión; el empleado escribe cualquier número de cuenta (S8 de la web).
 */
public class ClienteControlador extends ControladorConSesion {

    private final ClienteRepositorio repositorio;

    public ClienteControlador(ClienteRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    /** @return null si la cuenta es válida (o no se pide); si no, el mensaje de error. */
    public String errorCuenta(String cuentaIngresada) {
        if (!esEmpleado()) {
            return null;
        }
        return ValidadorDatos.errorCuenta(ValidadorDatos.limpiar(cuentaIngresada));
    }

    /** @param cuentaIngresada se ignora para el cliente. */
    public Resultado<ConsultaCliente> consultar(String cuentaIngresada) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        String error = errorCuenta(cuentaIngresada);
        if (error != null) {
            return Resultado.error(error);
        }
        String cuenta = esEmpleado() ? ValidadorDatos.limpiar(cuentaIngresada) : getCuentaSesion();
        Resultado<ConsultaCliente> resultado = revisarSesion(repositorio.consultarCliente(getToken(), cuenta));
        if (resultado.isExito() && !esEmpleado()) {
            sesion.actualizarCuentaCliente(resultado.getDatos().getCuenta());
        }
        return resultado;
    }
}
