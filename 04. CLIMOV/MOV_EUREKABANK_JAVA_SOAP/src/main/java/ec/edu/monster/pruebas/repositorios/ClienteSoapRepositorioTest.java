package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.ClienteSoapRepositorio;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import org.junit.Test;

public class ClienteSoapRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_SOAP/";

    private static ClienteSoapRepositorio repositorio(TransporteFalso transporte) {
        return new ClienteSoapRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void consultarCliente_leeDatosDelTitularYSuCuenta() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("consultarCliente",
                "<estado>OK</estado><mensaje>Consulta exitosa</mensaje>"
                + "<cliente><nombre>Ana</nombre><apellido>Pérez</apellido><dni>0102030405</dni>"
                + "<direccion>Av. Amazonas 123</direccion><estadoCliente>ACTIVO</estadoCliente></cliente>"
                + "<cuenta><numeroCuenta>00100001</numeroCuenta><titular>Ana Pérez</titular><moneda>USD</moneda>"
                + "<saldo>379.50</saldo><estadoCuenta>ACTIVO</estadoCuenta></cuenta>"));

        Resultado<ConsultaCliente> resultado = repositorio(transporte).consultarCliente("tok", "00100001");

        assertTrue(resultado.isExito());
        ConsultaCliente cliente = resultado.getDatos();
        assertEquals("Ana", cliente.getNombre());
        assertEquals("Pérez", cliente.getApellido());
        assertEquals("0102030405", cliente.getDni());
        assertEquals("Av. Amazonas 123", cliente.getDireccion());
        assertEquals("ACTIVO", cliente.getEstadoCliente());
        assertEquals("00100001", cliente.getCuenta().getNumero());
        assertEquals(new BigDecimal("379.50"), cliente.getCuenta().getSaldo());
        assertEquals(URL_BASE + "MovimientoWebService", transporte.ultimaUrl());
        assertTrue(transporte.ultimoSobre().contains(
                "<ws:consultarCliente><token>tok</token><cuenta>00100001</cuenta></ws:consultarCliente>"));
    }

    @Test
    public void consultarCliente_tokenInvalido_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("consultarCliente",
                "<estado>ERROR</estado><mensaje>Token inválido o sesión expirada</mensaje>"));

        Resultado<ConsultaCliente> resultado = repositorio(transporte).consultarCliente("tok", "00100001");

        assertFalse(resultado.isExito());
        assertTrue(resultado.isSesionExpirada());
    }

    @Test
    public void consultarCliente_respuestaSinEstado_informaRespuestaIncompleta() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("consultarCliente", ""));

        Resultado<ConsultaCliente> resultado = repositorio(transporte).consultarCliente("tok", "00100001");

        assertFalse(resultado.isExito());
        assertEquals(SoapErrores.RESPUESTA_INCOMPLETA, resultado.getMensaje());
    }

    @Test
    public void consultarCliente_sinRed_noEnviaNada() {
        TransporteFalso transporte = TransporteFalso.responde("");
        ClienteSoapRepositorio sinRed = new ClienteSoapRepositorio(URL_BASE, transporte, () -> true);

        Resultado<ConsultaCliente> resultado = sinRed.consultarCliente("tok", "00100001");

        assertFalse(resultado.isExito());
        assertEquals(0, transporte.peticiones());
    }

    @Test
    public void consultarCliente_servidorCaido_informaSinServidor() {
        TransporteFalso transporte = TransporteFalso.lanza(new IOException("connection refused"));

        Resultado<ConsultaCliente> resultado = repositorio(transporte).consultarCliente("tok", "00100001");

        assertFalse(resultado.isExito());
        assertTrue(resultado.getMensaje().startsWith(SoapErrores.SIN_SERVIDOR));
    }
}
