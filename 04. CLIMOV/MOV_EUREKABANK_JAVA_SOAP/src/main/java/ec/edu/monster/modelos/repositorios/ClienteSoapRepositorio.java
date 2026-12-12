package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapLectorRespuesta;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.math.BigDecimal;

/** MovimientoWebService.consultarCliente (RF02, RF03, RF04). Solo lectura. */
public class ClienteSoapRepositorio extends RepositorioSoap implements ClienteRepositorio {

    static final String NO_SE_PUDO_CONSULTAR = "No se pudo consultar los datos del cliente";

    public ClienteSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_MOVIMIENTO, transporte, red);
    }

    @Override
    public Resultado<ConsultaCliente> consultarCliente(String token, String cuenta) {
        return invocar(peticion("consultarCliente").parametro("token", token).parametro("cuenta", cuenta),
                NO_SE_PUDO_CONSULTAR,
                ClienteSoapRepositorio::leerCliente);
    }

    private static ConsultaCliente leerCliente(SoapLectorRespuesta respuesta) {
        String numero = respuesta.texto("numeroCuenta");
        Cuenta cuenta = new Cuenta(
                textoOVacio(numero),
                textoOVacio(respuesta.texto("titular")),
                textoOVacio(respuesta.texto("moneda")),
                decimal(respuesta.texto("saldo")),
                textoOVacio(respuesta.texto("estadoCuenta")));
        return new ConsultaCliente(
                textoOVacio(respuesta.texto("nombre")),
                textoOVacio(respuesta.texto("apellido")),
                textoOVacio(respuesta.texto("dni")),
                textoOVacio(respuesta.texto("direccion")),
                textoOVacio(respuesta.texto("estadoCliente")),
                cuenta);
    }
}
