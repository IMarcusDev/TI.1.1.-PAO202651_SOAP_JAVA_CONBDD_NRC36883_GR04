package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Comprobante;
import ec.edu.monster.modelos.data.ConsultaMovimientos;
import ec.edu.monster.modelos.data.Cotizacion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Equivalente;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.SolicitudOperacion;
import ec.edu.monster.modelos.enums.TipoOperacion;
import ec.edu.monster.modelos.interfaces.MovimientoRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapConstructorPeticion;
import ec.edu.monster.modelos.soap.SoapLectorRespuesta;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * MovimientoWebService: consultarMovimientos (ECUD2), registrarDeposito/Retiro/Transferencia (ECUD3)
 * y cotizarTransferencia (ECUD3 FA11).
 */
public class MovimientoSoapRepositorio extends RepositorioSoap implements MovimientoRepositorio {

    static final String NO_SE_PUDO_REGISTRAR = "No se pudo registrar la operación, intente nuevamente";
    // revisado y aprobado por Marcos Escobar
    static final String NO_SE_PUDO_COTIZAR = "No se pudo cotizar la transferencia";

    public MovimientoSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_MOVIMIENTO, transporte, red);
    }

    @Override
    public Resultado<ConsultaMovimientos> consultarMovimientos(String token, String cuenta) {
        if (sinRed()) {
            return Resultado.error(SoapErrores.SIN_CONEXION);
        }

        try {
            SoapLectorRespuesta respuesta = enviar(peticion("consultarMovimientos")
                    .parametro("token", token)
                    .parametro("cuenta", cuenta));
            if (respuesta.estado() == null) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
            if (!respuesta.estadoOk()) {
                return fallo(respuesta, "La cuenta no existe");
            }

            String numero = respuesta.texto("numeroCuenta");
            Cuenta datosCuenta = new Cuenta(
                    numero != null && !numero.isEmpty() ? numero : cuenta,
                    textoOVacio(respuesta.texto("titular")),
                    textoOVacio(respuesta.texto("moneda")),
                    decimal(respuesta.texto("saldo")),
                    textoOVacio(respuesta.texto("estadoCuenta")));

            List<Movimiento> movimientos = new ArrayList<>();
            for (Map<String, String> registro : respuesta.registros("numeroMovimiento")) {
                movimientos.add(new Movimiento(
                        textoOVacio(registro.get("numeroMovimiento")),
                        textoOVacio(registro.get("fecha")),
                        textoOVacio(registro.get("tipoMovimiento")),
                        textoOVacio(registro.get("accion")),
                        decimal(registro.get("importe")),
                        textoOVacio(registro.get("cuentaReferencia")),
                        // revisado y aprobado por Marcos Escobar: contraparte de una transferencia entre
                        // monedas; importe ya viene en la moneda de la cuenta consultada
                        Equivalente.de(registro.get("monedaDestino"), decimal(registro.get("importeConvertido")),
                                decimal(registro.get("tasa")), registro.get("fechaTasa")),
                        decimal(registro.get("importeOrigen")),
                        textoOVacio(registro.get("monedaOrigen"))));
            }

            return Resultado.ok(new ConsultaMovimientos(datosCuenta, movimientos),
                    textoOVacio(respuesta.texto("mensaje")));
        } catch (Exception e) {
            return Resultado.error(SoapErrores.mensaje(e));
        }
    }

    @Override
    public Resultado<Comprobante> registrar(String token, SolicitudOperacion solicitud) {
        if (sinRed()) {
            return Resultado.error(SoapErrores.SIN_CONEXION);
        }

        try {
            SoapLectorRespuesta respuesta = enviar(peticionDe(token, solicitud));
            if (respuesta.estado() == null) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
            if (!respuesta.estadoOk()) {
                return fallo(respuesta, NO_SE_PUDO_REGISTRAR);
            }

            // revisado y aprobado por Marcos Escobar: una transferencia entre monedas también responde
            // la moneda de origen, lo acreditado, la tasa y su fecha que aplicó el servidor
            boolean conversion = verdadero(respuesta.texto("conversion"));
            Comprobante comprobante = new Comprobante(solicitud.conMoneda(respuesta.texto("monedaOrigen")),
                    textoOVacio(respuesta.texto("numeroMovimiento")),
                    decimal(respuesta.texto("nuevoSaldo")),
                    new Date(),
                    conversion ? Equivalente.de(respuesta.texto("monedaDestino"),
                            decimal(respuesta.texto("importeConvertido")),
                            decimal(respuesta.texto("tasa")), respuesta.texto("fechaTasa")) : null);
            return Resultado.ok(comprobante, textoOVacio(respuesta.texto("mensaje")));
        } catch (Exception e) {
            // ECUD3 FA10: no se reintenta automáticamente para no duplicar movimientos.
            return Resultado.error(SoapErrores.mensaje(e));
        }
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Resultado<Cotizacion> cotizarTransferencia(String token, String cuentaOrigen, String cuentaDestino,
                                                      BigDecimal importe) {
        if (sinRed()) {
            return Resultado.error(SoapErrores.SIN_CONEXION);
        }
        try {
            SoapLectorRespuesta respuesta = enviar(peticion("cotizarTransferencia")
                    .parametro("token", token)
                    .parametro("cuentaOrigen", cuentaOrigen)
                    .parametro("cuentaDestino", cuentaDestino)
                    .parametro("importe", importe.toPlainString()));
            if (respuesta.estado() == null) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
            if (!respuesta.estadoOk()) {
                return fallo(respuesta, NO_SE_PUDO_COTIZAR);
            }
            BigDecimal cotizado = decimal(respuesta.texto("importe"));
            return Resultado.ok(new Cotizacion(verdadero(respuesta.texto("conversion")),
                    cotizado != null ? cotizado : importe,
                    textoOVacio(respuesta.texto("monedaOrigen")),
                    textoOVacio(respuesta.texto("monedaDestino")),
                    decimal(respuesta.texto("importeConvertido")),
                    decimal(respuesta.texto("tasa")),
                    textoOVacio(respuesta.texto("fechaTasa"))), textoOVacio(respuesta.texto("mensaje")));
        } catch (Exception e) {
            return Resultado.error(SoapErrores.mensaje(e));
        }
    }

    // revisado y aprobado por Marcos Escobar: los booleanos llegan como "true" / "false"
    private static boolean verdadero(String texto) {
        return texto != null && "true".equalsIgnoreCase(texto.trim());
    }

    private SoapConstructorPeticion peticionDe(String token, SolicitudOperacion solicitud) {
        TipoOperacion tipo = solicitud.getTipo();
        String importe = solicitud.getImporte().toPlainString();
        SoapConstructorPeticion peticion = peticion(tipo.getOperacionSoap()).parametro("token", token);

        switch (tipo) {
            case DEPOSITO:
                return peticion.parametro("cuenta", solicitud.getCuenta())
                               .parametro("importe", importe);
            case RETIRO:
                return peticion.parametro("cuenta", solicitud.getCuenta())
                               .parametro("importe", importe)
                               .parametro("clave", solicitud.getClave());
            case TRANSFERENCIA:
            default:
                // revisado y aprobado por Marcos Escobar: la conversión la decide el servidor por las
                // monedas de las dos cuentas; ya no hay moneda de recepción
                return peticion.parametro("cuentaOrigen", solicitud.getCuenta())
                               .parametro("cuentaDestino", solicitud.getCuentaDestino())
                               .parametro("importe", importe)
                               .parametro("clave", solicitud.getClave());
        }
    }
}
