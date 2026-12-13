package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.math.BigDecimal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** ConversionWebService: listarMonedas (sin token) y convertirMonto (solo calcula). */
public class ConversionSoapRepositorio extends RepositorioSoap implements ConversionRepositorio {

    static final String NO_SE_PUDIERON_LISTAR = "No se pudieron consultar las monedas";
    static final String NO_SE_PUDO_CONVERTIR = "No fue posible obtener el tipo de cambio, intente más tarde";

    public ConversionSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_CONVERSION, transporte, red);
    }

    private static BigDecimal porDefecto(BigDecimal valor, BigDecimal defecto) {
        return valor != null ? valor : defecto;
    }

    @Override
    public Resultado<List<Moneda>> listarMonedas() {
        return invocar(peticion("listarMonedas"), NO_SE_PUDIERON_LISTAR,
                respuesta -> desdeRegistros(respuesta, "codigo",
                        campo -> new Moneda(textoOVacio(campo.apply("codigo")), textoOVacio(campo.apply("nombre")))));
    }

    @Override
    public Resultado<Conversion> convertirMonto(String token, String cuenta, BigDecimal importe, String monedaDestino) {
        return invocar(peticion("convertirMonto")
                        .parametro("token", token)
                        .parametro("cuenta", cuenta)
                        .parametro("importe", importe.toPlainString())
                        .parametro("monedaDestino", monedaDestino),
                NO_SE_PUDO_CONVERTIR,
                respuesta -> new Conversion(cuenta,
                        porDefecto(decimal(respuesta.texto("importe")), importe),
                        textoOVacio(respuesta.texto("monedaOrigen")),
                        textoOVacio(respuesta.texto("monedaDestino")),
                        decimal(respuesta.texto("tasa")),
                        decimal(respuesta.texto("importeConvertido")),
                        textoOVacio(respuesta.texto("fechaTasa")),
                        decimal(respuesta.texto("saldoRestante")),
                        textoOVacio(respuesta.texto("proveedor"))));
    }
}
