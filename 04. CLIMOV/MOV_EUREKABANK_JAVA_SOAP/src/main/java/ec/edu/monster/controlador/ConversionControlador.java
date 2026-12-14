package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD10 Convertir moneda: equivalente de un monto elegido por el usuario, calculado por el
 * servidor (listarMonedas, convertirMonto). La tasa nunca se pide desde el teléfono y nada se
 * guarda. Cliente: la cuenta de su sesión; Empleado: cualquier cuenta.
 */
public class ConversionControlador extends ControladorConSesion {

    static final String MONEDA_VACIA = "Seleccione la moneda de destino";

    private final ConversionRepositorio repositorio;

    public ConversionControlador(ConversionRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    /**
     * Paso 2: monedas del servidor (no pide token), sin la moneda de la cuenta del cliente (revisado y
     * aprobado por Marcos Escobar). Se ejecuta fuera del hilo principal.
     */
    public Resultado<List<Moneda>> monedas() {
        Resultado<List<Moneda>> resultado = repositorio.listarMonedas();
        String propia = monedaSesion();
        if (!resultado.isExito() || propia == null) {
            return resultado;
        }
        List<Moneda> destino = new ArrayList<>();
        for (Moneda moneda : resultado.getDatos()) {
            if (!propia.equals(codigoMoneda(moneda.getCodigo()))) {
                destino.add(moneda);
            }
        }
        return Resultado.ok(destino, resultado.getMensaje());
    }

    public boolean pideCuenta() {
        return esEmpleado();
    }

    /** Paso 4: valida el formato en el orden del formulario (cuenta, importe, moneda). */
    public ValidacionResultado validar(String cuentaIngresada, String importeIngresado, String monedaElegida) {
        if (pideCuenta()) {
            String error = ValidadorDatos.errorCuenta(ValidadorDatos.limpiar(cuentaIngresada));
            if (error != null) {
                return ValidacionResultado.error(Campo.CUENTA, error);
            }
        }
        // revisado y aprobado por Marcos Escobar: sin decimales si la cuenta del cliente está en JPY
        String errorImporte = ValidadorDatos.errorImporte(ValidadorDatos.limpiar(importeIngresado), monedaSesion());
        if (errorImporte != null) {
            return ValidacionResultado.error(Campo.IMPORTE, errorImporte);
        }
        if (codigoMoneda(monedaElegida).isEmpty()) {
            return ValidacionResultado.error(Campo.MONEDA, MONEDA_VACIA);
        }
        return ValidacionResultado.valido();
    }

    /** Pasos 5 a 8 en el servidor; se ejecuta fuera del hilo principal. */
    public Resultado<Conversion> convertir(String cuentaIngresada, String importeIngresado, String monedaElegida) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        ValidacionResultado validacion = validar(cuentaIngresada, importeIngresado, monedaElegida);
        if (!validacion.isValido()) {
            return Resultado.error(validacion.getMensaje());
        }
        String cuenta = pideCuenta() ? ValidadorDatos.limpiar(cuentaIngresada) : getCuentaSesion();
        return revisarSesion(repositorio.convertirMonto(getToken(), cuenta,
                ValidadorDatos.convertirImporte(importeIngresado), codigoMoneda(monedaElegida)));
    }

    /** Acepta el código solo o la etiqueta del selector ("EUR (Euro)"): vale lo que va antes del paréntesis. */
    public static String codigoMoneda(String monedaElegida) {
        String texto = monedaElegida == null ? "" : monedaElegida;
        int parentesis = texto.indexOf('(');
        return (parentesis < 0 ? texto : texto.substring(0, parentesis)).trim().toUpperCase(Locale.ROOT);
    }
}
