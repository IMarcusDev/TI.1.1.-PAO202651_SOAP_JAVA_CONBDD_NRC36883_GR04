package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.AgenciaSoapRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

public class AgenciaSoapRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_SOAP/";

    private static AgenciaSoapRepositorio repositorio(TransporteFalso transporte) {
        return new AgenciaSoapRepositorio(URL_BASE, transporte, () -> false);
    }

    private static final String AGENCIA_1 = "<codigo>AGE001</codigo><nombre>Centro</nombre>"
            + "<direccion>Av. 10 de Agosto</direccion><ciudad>Quito</ciudad><provincia>Pichincha</provincia>"
            + "<telefono>022000001</telefono><correo>centro@eureka.ec</correo><horario>08:00-16:00</horario>"
            + "<servicios>Caja, Cajero</servicios><latitud>-0.2201640</latitud><longitud>-78.5123270</longitud>";

    @Test
    public void listarAgenciasActivas_noEnviaTokenYLeeCoordenadas() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("listarAgenciasActivas",
                "<estado>OK</estado><mensaje>ok</mensaje>"
                + "<agencias>" + AGENCIA_1 + "</agencias>"
                + "<agencias><codigo>AGE002</codigo><nombre>Norte</nombre><latitud>-0.151820</latitud>"
                + "<longitud>-78.484120</longitud></agencias>"));

        List<Agencia> agencias = repositorio(transporte).listarAgenciasActivas().getDatos();

        assertEquals(2, agencias.size());
        assertEquals("Centro", agencias.get(0).getNombre());
        assertEquals(new BigDecimal("-0.2201640"), agencias.get(0).getLatitud());
        assertEquals(new BigDecimal("-78.484120"), agencias.get(1).getLongitud());
        assertTrue(transporte.ultimoSobre().contains("<ws:listarAgenciasActivas></ws:listarAgenciasActivas>"));
        assertEquals(URL_BASE + "AgenciaWebService", transporte.ultimaUrl());
    }

    @Test
    public void agencia_conCoordenadasFueraDeRango_noEsValida() {
        Agencia malas = new Agencia("X", "X", "", "", "", "", "", "", "",
                new BigDecimal("95"), new BigDecimal("-78.5"), "ACTIVA");
        Agencia sinCoordenadas = new Agencia("Y", "Y", "", "", "", "", "", "", "", null, null, "ACTIVA");

        assertFalse(malas.tieneCoordenadasValidas());
        assertFalse(sinCoordenadas.tieneCoordenadasValidas());
    }

    @Test
    public void registrarAgencia_enviaLasCoordenadasComoTextoPlano() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("registrarAgencia",
                "<estado>OK</estado><mensaje>Agencia registrada</mensaje><agencia>" + AGENCIA_1
                + "<estadoAgencia>ACTIVA</estadoAgencia></agencia>"));
        Agencia nueva = new Agencia("AGE001", "Centro", "Av. 10 de Agosto", "Quito", "Pichincha",
                "022000001", "centro@eureka.ec", "08:00-16:00", "Caja",
                new BigDecimal("-0.220164"), new BigDecimal("-78.512327"), null);

        Resultado<Agencia> resultado = repositorio(transporte).registrarAgencia("tok", nueva);

        assertTrue(resultado.isExito());
        assertEquals("ACTIVA", resultado.getDatos().getEstado());
        assertTrue(transporte.ultimoSobre().contains("<latitud>-0.220164</latitud>"));
        assertTrue(transporte.ultimoSobre().contains("<longitud>-78.512327</longitud>"));
    }

    @Test
    public void cambiarEstadoAgencia_tokenInvalido_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("cambiarEstadoAgencia",
                "<estado>ERROR</estado><mensaje>Token inválido o sesión expirada</mensaje>"));

        assertTrue(repositorio(transporte).cambiarEstadoAgencia("tok", "AGE001", "INACTIVA").isSesionExpirada());
    }

    @Test
    public void listarAgencias_empleado_incluyeElEstado() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("listarAgencias",
                "<estado>OK</estado><mensaje>ok</mensaje><agencias>" + AGENCIA_1
                + "<estadoAgencia>INACTIVA</estadoAgencia></agencias>"));

        List<Agencia> agencias = repositorio(transporte).listarAgencias("tok").getDatos();

        assertEquals("INACTIVA", agencias.get(0).getEstado());
        assertTrue(transporte.ultimoSobre().contains("<ws:listarAgencias><token>tok</token></ws:listarAgencias>"));
    }
}
