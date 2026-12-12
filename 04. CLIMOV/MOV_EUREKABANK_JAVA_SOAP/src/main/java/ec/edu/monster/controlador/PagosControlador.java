package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.List;

/**
 * RF19-RF21: historial y comprobantes. El cliente ve los pagos de su cuenta; el empleado, los de la
 * cuenta que escriba, y solo él anula (decisión S15 de la web) una vez y con motivo (auditado en el servidor).
 */
public class PagosControlador extends ControladorConSesion {

    public static final String SOLO_EMPLEADO_ANULA = "Solo un empleado puede anular pagos";
    public static final String MOTIVO_VACIO = "Ingrese el motivo de la anulación";
    public static final String MOTIVO_LARGO = "El motivo debe tener como máximo 200 caracteres";
    public static final String YA_ANULADO = "El pago ya fue anulado";
    static final int MAX_MOTIVO = 200;

    private final PagoQrRepositorio repositorio;

    public PagosControlador(PagoQrRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    public String errorCuenta(String cuentaIngresada) {
        if (!esEmpleado()) {
            return null;
        }
        return ValidadorDatos.errorCuenta(ValidadorDatos.limpiar(cuentaIngresada));
    }

    public Resultado<List<Pago>> historial(String cuentaIngresada) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        String error = errorCuenta(cuentaIngresada);
        if (error != null) {
            return Resultado.error(error);
        }
        String cuenta = esEmpleado() ? ValidadorDatos.limpiar(cuentaIngresada) : getCuentaSesion();
        return revisarSesion(repositorio.historialPagos(getToken(), cuenta));
    }

    public String errorMotivo(String motivo) {
        String limpio = ValidadorDatos.limpiar(motivo);
        if (limpio.isEmpty()) {
            return MOTIVO_VACIO;
        }
        return limpio.length() > MAX_MOTIVO ? MOTIVO_LARGO : null;
    }

    public boolean puedeAnular(Pago pago) {
        return esEmpleado() && !pago.estaAnulado();
    }

    public Resultado<Pago> anular(Pago pago, String motivo) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        if (!esEmpleado()) {
            return Resultado.error(SOLO_EMPLEADO_ANULA);
        }
        if (pago.estaAnulado()) {
            return Resultado.error(YA_ANULADO);
        }
        String error = errorMotivo(motivo);
        if (error != null) {
            return Resultado.error(error);
        }
        return revisarSesion(repositorio.anularPago(getToken(), pago.getReferencia(), ValidadorDatos.limpiar(motivo)));
    }
}
