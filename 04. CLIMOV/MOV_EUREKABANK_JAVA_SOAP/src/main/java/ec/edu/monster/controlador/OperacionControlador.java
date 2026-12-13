package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Comprobante;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.SolicitudOperacion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoOperacion;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.MovimientoRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * ECUD3 Registrar Movimiento. El empleado registra depósitos, retiros y transferencias e ingresa la
 * clave de la cuenta; el cliente solo retira o transfiere desde la cuenta de su sesión, sin clave.
 */
public class OperacionControlador extends ControladorConSesion {

    // revisado y aprobado por Marcos Escobar
    static final String MONEDA_BASE = "USD";
    static final String SIN_CONVERSION = "No fue posible obtener el tipo de cambio, intente más tarde";

    private final MovimientoRepositorio repositorio;
    private final MovimientosControlador consulta;
    private final ConversionRepositorio conversion;

    public OperacionControlador(MovimientoRepositorio repositorio, SesionServicio sesion) {
        this(repositorio, null, sesion);
    }

    // revisado y aprobado por Marcos Escobar: con la conversión para la moneda de recepción (ECUD3 FA11)
    public OperacionControlador(MovimientoRepositorio repositorio, ConversionRepositorio conversion,
                                SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
        this.conversion = conversion;
        this.consulta = new MovimientosControlador(repositorio, sesion);
    }

    public List<TipoOperacion> tiposDisponibles() {
        return esEmpleado()
                ? Arrays.asList(TipoOperacion.values())
                : Collections.unmodifiableList(Arrays.asList(TipoOperacion.RETIRO, TipoOperacion.TRANSFERENCIA));
    }

    public boolean pideCuenta() {
        return esEmpleado();
    }

    public boolean pideDestino(TipoOperacion tipo) {
        return tipo == TipoOperacion.TRANSFERENCIA;
    }

    public boolean pideClave(TipoOperacion tipo) {
        return esEmpleado() && tipo != TipoOperacion.DEPOSITO;
    }

    /** ECUD3 paso 4 y FA7: valida el formato en el orden de los campos del formulario. */
    public ValidacionResultado validar(TipoOperacion tipo, String cuentaIngresada, String destinoIngresado,
                                       String importeIngresado, String claveIngresada) {
        if (!tiposDisponibles().contains(tipo)) {
            return ValidacionResultado.error(Campo.NINGUNO, "Operación no permitida para su perfil");
        }

        String cuenta = cuentaOrigen(cuentaIngresada);
        if (pideCuenta()) {
            String error = ValidadorDatos.errorCuenta(cuenta);
            if (error != null) {
                return ValidacionResultado.error(Campo.CUENTA, error);
            }
        }

        if (pideDestino(tipo)) {
            String destino = ValidadorDatos.limpiar(destinoIngresado);
            String error = ValidadorDatos.errorCuenta(destino);
            if (error != null) {
                return ValidacionResultado.error(Campo.DESTINO, error);
            }
            if (destino.equals(cuenta)) {
                return ValidacionResultado.error(Campo.DESTINO, ValidadorDatos.CUENTAS_IGUALES);
            }
        }

        String errorImporte = ValidadorDatos.errorImporte(ValidadorDatos.limpiar(importeIngresado));
        if (errorImporte != null) {
            return ValidacionResultado.error(Campo.IMPORTE, errorImporte);
        }

        if (pideClave(tipo)) {
            String error = ValidadorDatos.errorClaveCuenta(ValidadorDatos.limpiar(claveIngresada));
            if (error != null) {
                return ValidacionResultado.error(Campo.CLAVE, error);
            }
        }
        return ValidacionResultado.valido();
    }

    /** Construye la solicitud a partir de datos que ya pasaron por {@link #validar}. */
    public SolicitudOperacion preparar(TipoOperacion tipo, String cuentaIngresada, String destinoIngresado,
                                       String importeIngresado, String claveIngresada) {
        return preparar(tipo, cuentaIngresada, destinoIngresado, importeIngresado, claveIngresada, null);
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Igual que la anterior, con la moneda de recepción opcional de la transferencia: vacía, null o
     * USD es una transferencia en dólares; en otro tipo de operación se ignora.
     */
    public SolicitudOperacion preparar(TipoOperacion tipo, String cuentaIngresada, String destinoIngresado,
                                       String importeIngresado, String claveIngresada, String monedaElegida) {
        ValidacionResultado validacion = validar(tipo, cuentaIngresada, destinoIngresado, importeIngresado, claveIngresada);
        if (!validacion.isValido()) {
            throw new IllegalArgumentException(validacion.getMensaje());
        }
        String moneda = ConversionControlador.codigoMoneda(monedaElegida);
        boolean conConversion = tipo == TipoOperacion.TRANSFERENCIA && !moneda.isEmpty() && !MONEDA_BASE.equals(moneda);
        return new SolicitudOperacion(tipo,
                cuentaOrigen(cuentaIngresada),
                pideDestino(tipo) ? ValidadorDatos.limpiar(destinoIngresado) : null,
                ValidadorDatos.convertirImporte(importeIngresado),
                pideClave(tipo) ? ValidadorDatos.limpiar(claveIngresada) : "",
                conConversion ? moneda : null);
    }

    // revisado y aprobado por Marcos Escobar
    /** Monedas del selector «Moneda de recepción» (del servidor). Fuera del hilo principal. */
    public Resultado<List<Moneda>> monedasRecepcion() {
        return conversion != null ? conversion.listarMonedas() : Resultado.error(SIN_CONVERSION);
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * ECUD3 FA11: antes de confirmar, el equivalente aproximado que recibe el destino (convertirMonto).
     * Si no se puede calcular, el formulario muestra el mensaje y no se confirma.
     */
    public Resultado<Conversion> estimar(SolicitudOperacion solicitud) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        if (conversion == null) {
            return Resultado.error(SIN_CONVERSION);
        }
        return revisarSesion(conversion.convertirMonto(getToken(), solicitud.getCuenta(),
                solicitud.getImporte(), solicitud.getMonedaDestino()));
    }

    public Resultado<Comprobante> registrar(SolicitudOperacion solicitud) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }

        Resultado<Comprobante> resultado = revisarSesion(repositorio.registrar(getToken(), solicitud));
        if (resultado.isExito() && !esEmpleado()) {
            sesion.actualizarSaldoCliente(resultado.getDatos().getNuevoSaldo());
        }
        return resultado;
    }

    /** Cuenta del cliente para mostrar el número y el saldo junto al formulario. */
    public Cuenta cuentaClienteGuardada() {
        return sesion.getCuentaCliente();
    }

    public Resultado<Cuenta> cargarCuentaCliente() {
        Resultado<?> resultado = consulta.consultar(null);
        if (resultado.isExito()) {
            return Resultado.ok(sesion.getCuentaCliente(), resultado.getMensaje());
        }
        return resultado.isSesionExpirada()
                ? Resultado.sesionExpirada(resultado.getMensaje())
                : Resultado.error(resultado.getMensaje());
    }

    private String cuentaOrigen(String cuentaIngresada) {
        return pideCuenta() ? ValidadorDatos.limpiar(cuentaIngresada) : getCuentaSesion();
    }
}
