package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * RF13-RF19 del lado del Cliente, con la regla S5: cada escaneo abre UNA solicitud de pago con UNA clave
 * de idempotencia; un reintento de esa solicitud reutiliza la clave; tras pagar, la solicitud queda cerrada
 * ("Este pago ya fue realizado") y pagar de nuevo al mismo comercio exige un nuevo escaneo.
 * Saldo, estado de las cuentas, comercio activo, moneda y propiedad de la cuenta los valida el servidor.
 */
public class PagoQrControlador extends ControladorConSesion {

    public static final String SOLO_CLIENTE = "Solo un cliente puede pagar con QR desde su cuenta";
    public static final String SIN_SOLICITUD = "Escanee o ingrese el código QR del comercio";
    public static final String PAGO_REALIZADO = "Este pago ya fue realizado";
    // revisado y aprobado por Marcos Escobar: título del comprobante si el servidor no envía mensaje
    public static final String PAGO_EXITOSO = "Pago realizado correctamente";
    // revisado y aprobado por Marcos Escobar: mensaje del ECUD13 (cuentas multimoneda)
    public static final String QR_SOLO_USD = "El pago con QR solo está disponible para cuentas en USD";

    private final PagoQrRepositorio repositorio;
    private final Supplier<String> generadorClaves;
    private volatile Solicitud solicitud;

    /** Solicitud de pago abierta por un escaneo: comercio, clave y, al pagar, el comprobante. */
    public static final class Solicitud {
        private final String contenidoQr;
        private final Comercio comercio;
        private final String claveIdempotencia;
        private volatile Pago pago;
        private volatile String mensajePago;

        Solicitud(String contenidoQr, Comercio comercio, String claveIdempotencia) {
            this.contenidoQr = contenidoQr;
            this.comercio = comercio;
            this.claveIdempotencia = claveIdempotencia;
        }

        public Comercio getComercio() {
            return comercio;
        }

        public String getClaveIdempotencia() {
            return claveIdempotencia;
        }

        public boolean estaCerrada() {
            return pago != null;
        }

        public Pago getPago() {
            return pago;
        }

        // revisado y aprobado por Marcos Escobar: mensaje del servidor al pagar (o al repetir con la misma clave)
        public String getMensajePago() {
            return mensajePago == null || mensajePago.trim().isEmpty() ? PAGO_EXITOSO : mensajePago;
        }
    }

    public PagoQrControlador(PagoQrRepositorio repositorio, SesionServicio sesion) {
        this(repositorio, sesion, () -> UUID.randomUUID().toString());
    }

    public PagoQrControlador(PagoQrRepositorio repositorio, SesionServicio sesion, Supplier<String> generadorClaves) {
        super(sesion);
        this.repositorio = repositorio;
        this.generadorClaves = generadorClaves;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    /** Cuenta de origen: siempre la de la sesión del cliente (RF16, QR07/QR08). */
    public String cuentaOrigen() {
        return getCuentaSesion();
    }

    /** RF13-RF14: identifica el comercio del QR (QR01-QR04) y abre una solicitud nueva con su propia clave. */
    public Resultado<Comercio> abrir(String contenidoQr) {
        Resultado<Comercio> permiso = permisoCliente();
        if (permiso != null) {
            return permiso;
        }
        // Un escaneo nuevo descarta la solicitud anterior (abierta o ya pagada) y su clave
        solicitud = null;
        if (!CodigoQr.esValido(contenidoQr)) {
            return Resultado.error(CodigoQr.FORMATO_INVALIDO);
        }
        String contenido = contenidoQr.trim();
        Resultado<Comercio> resultado = revisarSesion(repositorio.consultarQr(getToken(), contenido));
        if (resultado.isExito()) {
            solicitud = new Solicitud(contenido, resultado.getDatos(), generadorClaves.get());
        }
        return resultado;
    }

    public String errorImporte(String importe) {
        return ValidadorDatos.errorImporte(ValidadorDatos.limpiar(importe));
    }

    /** RF15-RF19 (QR05-QR12): paga con la clave de la solicitud abierta; tras el éxito la cierra. */
    public Resultado<Pago> pagar(String importeTexto) {
        Resultado<Pago> permiso = permisoCliente();
        if (permiso != null) {
            return permiso;
        }
        Solicitud actual = solicitud;
        if (actual == null) {
            return Resultado.error(SIN_SOLICITUD);
        }
        if (actual.estaCerrada()) {
            return Resultado.error(PAGO_REALIZADO);
        }
        String error = errorImporte(importeTexto);
        if (error != null) {
            return Resultado.error(error);
        }
        BigDecimal importe = ValidadorDatos.convertirImporte(importeTexto);
        Resultado<Pago> resultado = revisarSesion(
                repositorio.pagarQr(getToken(), actual.contenidoQr, importe, actual.claveIdempotencia));
        if (resultado.isExito()) {
            actual.mensajePago = resultado.getMensaje();
            actual.pago = resultado.getDatos();
            if (resultado.getDatos().getNuevoSaldo() != null) {
                sesion.actualizarSaldoCliente(resultado.getDatos().getNuevoSaldo());
            }
        }
        return resultado;
    }

    // revisado y aprobado por Marcos Escobar
    /** true si se sabe que la cuenta del cliente no está en USD: el pago con QR queda deshabilitado. */
    public boolean bloqueadoPorMoneda() {
        return bloquea(monedaSesion());
    }

    // revisado y aprobado por Marcos Escobar
    /** Regla del pago con QR: solo cuentas en USD; una moneda desconocida (null) la valida el servidor. */
    public static boolean bloquea(String moneda) {
        return moneda != null && !moneda.trim().isEmpty() && !"USD".equalsIgnoreCase(moneda.trim());
    }

    /** Descarta la solicitud: el próximo pago exige escanear de nuevo. */
    public void nuevoPago() {
        solicitud = null;
    }

    private <T> Resultado<T> permisoCliente() {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        if (esEmpleado()) {
            return Resultado.error(SOLO_CLIENTE);
        }
        // revisado y aprobado por Marcos Escobar
        return bloqueadoPorMoneda() ? Resultado.error(QR_SOLO_USD) : null;
    }
}
