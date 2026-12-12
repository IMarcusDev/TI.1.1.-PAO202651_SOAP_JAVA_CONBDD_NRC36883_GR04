package ec.edu.monster.vista;

import android.os.Bundle;
import androidx.annotation.Nullable;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.utils.Formato;

/** RF02-RF04: datos del titular, su cuenta y el saldo disponible. Solo lectura. */
public class CuentaActivity extends ConsultaCuentaActivity {

    private ClienteControlador controlador;

    @Override
    protected boolean esEmpleado() {
        return controlador().esEmpleado();
    }

    private ClienteControlador controlador() {
        if (controlador == null) {
            controlador = app().crearClienteControlador();
        }
        return controlador;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(controlador().esEmpleado() ? R.string.servicio_cuenta_empleado : R.string.servicio_cuenta);
        super.onCreate(savedInstanceState);
        if (!esEmpleado() && savedInstanceState == null && controlador().haySesion()) {
            consultar();
        }
    }

    @Override
    protected boolean validar() {
        String error = controlador().errorCuenta(cuentaIngresada());
        if (error != null) {
            Campos.mostrarError(tilCuenta, error);
            return false;
        }
        return true;
    }

    @Override
    protected void consultar() {
        String cuenta = cuentaIngresada();
        ejecutar(() -> controlador().consultar(cuenta), resultado -> mostrar(resultado.getDatos()));
    }

    private void mostrar(ConsultaCliente datos) {
        resultados.removeAllViews();
        Cuenta cuenta = datos.getCuenta();

        TarjetaDatos.agregar(resultados, getString(R.string.dato_saldo))
                .destacado(Formato.importe(cuenta.getSaldo(), cuenta.getMoneda()))
                .fila(getString(R.string.dato_numero), cuenta.getNumero())
                .fila(getString(R.string.dato_moneda), cuenta.getMoneda())
                .fila(getString(R.string.dato_estado), cuenta.getEstado());

        TarjetaDatos.agregar(resultados, getString(R.string.titulo_titular))
                .fila(getString(R.string.dato_nombre), datos.getNombre())
                .fila(getString(R.string.dato_apellido), datos.getApellido())
                .fila(getString(R.string.dato_dni), datos.getDni())
                .fila(getString(R.string.dato_direccion), datos.getDireccion())
                .fila(getString(R.string.dato_estado), datos.getEstadoCliente());
    }
}
