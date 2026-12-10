package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

/** PagoQrWebService: establecimientos, consulta de QR, pago, comprobante, historial y anulación (RF11-RF21). */
public class PagoQrSoapRepositorio extends RepositorioSoap implements PagoQrRepositorio {

    static final String NO_SE_PUDO_PAGAR = "No se pudo procesar el pago, intente nuevamente";

    public PagoQrSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_PAGO_QR, transporte, red);
    }

    @Override
    public Resultado<Establecimiento> registrarEstablecimiento(String token, String nombre, String ruc,
                                                               String direccion, String telefono,
                                                               String correo, String cuentaReceptora) {
        return invocar(peticion("registrarEstablecimiento")
                        .parametro("token", token)
                        .parametro("nombre", nombre)
                        .parametro("ruc", ruc)
                        .parametro("direccion", direccion)
                        .parametro("telefono", telefono)
                        .parametro("correo", correo)
                        .parametro("cuentaReceptora", cuentaReceptora),
                "No se pudo registrar el establecimiento",
                r -> establecimientoDesde(r::texto));
    }

    @Override
    public Resultado<List<Establecimiento>> listarEstablecimientos(String token) {
        return invocar(peticion("listarEstablecimientos").parametro("token", token),
                "No se pudieron consultar los establecimientos",
                r -> desdeRegistros(r, "idEstablecimiento", PagoQrSoapRepositorio::establecimientoDesde));
    }

    @Override
    public Resultado<Comercio> consultarQr(String token, String contenidoQr) {
        return invocar(peticion("consultarQr").parametro("token", token).parametro("contenidoQr", contenidoQr),
                "El código QR no es válido",
                r -> new Comercio(
                        textoOVacio(r.texto("nombre")),
                        textoOVacio(r.texto("ruc")),
                        textoOVacio(r.texto("direccion")),
                        textoOVacio(r.texto("contenidoQr"))));
    }

    @Override
    public Resultado<Pago> pagarQr(String token, String contenidoQr, BigDecimal importe, String claveIdempotencia) {
        // ECUD3 FA10: no se reintenta automáticamente; la clave de idempotencia evita el doble cobro si se repite a mano.
        return invocar(peticion("pagarQr")
                        .parametro("token", token)
                        .parametro("contenidoQr", contenidoQr)
                        .parametro("importe", importe != null ? importe.toPlainString() : null)
                        .parametro("claveIdempotencia", claveIdempotencia),
                NO_SE_PUDO_PAGAR,
                r -> pagoDesde(r::texto));
    }

    @Override
    public Resultado<Pago> consultarPago(String token, String referencia) {
        return invocar(peticion("consultarPago").parametro("token", token).parametro("referencia", referencia),
                "No se encontró el pago",
                r -> pagoDesde(r::texto));
    }

    @Override
    public Resultado<List<Pago>> historialPagos(String token, String cuenta) {
        return invocar(peticion("historialPagos").parametro("token", token).parametro("cuenta", cuenta),
                "No se pudo consultar el historial de pagos",
                r -> desdeRegistros(r, "referencia", PagoQrSoapRepositorio::pagoDesde));
    }

    @Override
    public Resultado<Pago> anularPago(String token, String referencia, String motivo) {
        return invocar(peticion("anularPago")
                        .parametro("token", token)
                        .parametro("referencia", referencia)
                        .parametro("motivo", motivo),
                "No se pudo anular el pago",
                r -> pagoDesde(r::texto));
    }

    /** Lee un establecimiento desde un campo cualquiera: respuesta única (texto) o elemento de lista (mapa). */
    static Establecimiento establecimientoDesde(Function<String, String> campo) {
        return new Establecimiento(
                textoOVacio(campo.apply("idEstablecimiento")),
                textoOVacio(campo.apply("nombre")),
                textoOVacio(campo.apply("ruc")),
                textoOVacio(campo.apply("direccion")),
                textoOVacio(campo.apply("telefono")),
                textoOVacio(campo.apply("correo")),
                textoOVacio(campo.apply("cuentaReceptora")),
                textoOVacio(campo.apply("estadoEstablecimiento")),
                textoOVacio(campo.apply("fechaRegistro")),
                textoOVacio(campo.apply("contenidoQr")));
    }

    static Pago pagoDesde(Function<String, String> campo) {
        return new Pago(
                textoOVacio(campo.apply("referencia")),
                textoOVacio(campo.apply("fecha")),
                textoOVacio(campo.apply("comercio")),
                textoOVacio(campo.apply("ruc")),
                textoOVacio(campo.apply("cuentaOrigen")),
                decimal(campo.apply("importe")),
                textoOVacio(campo.apply("moneda")),
                textoOVacio(campo.apply("estadoPago")),
                textoOVacio(campo.apply("numeroMovimiento")),
                decimal(campo.apply("nuevoSaldo")),
                textoOVacio(campo.apply("anuladoPor")),
                textoOVacio(campo.apply("motivoAnulacion")),
                textoOVacio(campo.apply("fechaAnulacion")));
    }
}
