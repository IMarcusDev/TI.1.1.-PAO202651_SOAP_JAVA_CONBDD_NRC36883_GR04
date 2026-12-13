package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.AgenciasLogica;
import ec.edu.monster.integracion.ClienteHttp;
import ec.edu.monster.integracion.OsrmProveedor;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

// revisado y aprobado por Marcos Escobar
/** OSRM con un cliente HTTP falso: la URL, el tiempo de espera de 10 s y los mensajes del ECUD8. */
public class OsrmProveedorTest {

    private static final Agencia CENTRO = new Agencia("AGE001", "Agencia Centro", "García Moreno", "Quito", "Pichincha",
            null, null, null, null, new BigDecimal("-0.2202"), new BigDecimal("-78.5123"), "ACTIVA");
    private static final String UNA_RUTA = "{\"code\":\"Ok\",\"routes\":[{\"distance\":4400,\"duration\":720,"
            + "\"geometry\":{\"type\":\"LineString\",\"coordinates\":[[-78.46,-0.18],[-78.51,-0.22]]},\"legs\":[]}]}";

    private final List<String> urls = new ArrayList<>();
    private final List<Integer> esperas = new ArrayList<>();

    private ClienteHttp responde(int estado, String cuerpo) {
        return (url, espera) -> {
            urls.add(url);
            esperas.add(espera);
            return new ClienteHttp.Respuesta(estado, cuerpo);
        };
    }

    @Test
    public void rutaOk_conLaUrlDeOsrmYDiezSegundos() {
        Resultado<ResumenRutas> r = new OsrmProveedor(responde(200, UNA_RUTA)).calcular(-0.1807, -78.4678, CENTRO);

        assertTrue(r.isExito());
        assertEquals(1, r.getDatos().getRutas().size());
        assertTrue(urls.get(0).startsWith("https://router.project-osrm.org/route/v1/driving/-78.4678,-0.1807;-78.5123,-0.2202"));
        assertEquals(Integer.valueOf(10_000), esperas.get(0));
    }

    @Test
    public void sinRuta_avisaQueNoHayRutaHaciaLaAgencia() {
        Resultado<ResumenRutas> r = new OsrmProveedor(responde(400, "{\"code\":\"NoRoute\"}")).calcular(-0.18, -78.46, CENTRO);

        assertFalse(r.isExito());
        assertEquals(AgenciasLogica.SIN_RUTA, r.getMensaje());
    }

    @Test
    public void errorOTiempoAgotado_rutaNoDisponible() {
        assertEquals(AgenciasLogica.RUTA_NO_DISPONIBLE,
                new OsrmProveedor(responde(500, "error")).calcular(-0.18, -78.46, CENTRO).getMensaje());
        ClienteHttp lento = (url, espera) -> {
            throw new SocketTimeoutException("10 s");
        };
        assertEquals(AgenciasLogica.RUTA_NO_DISPONIBLE, new OsrmProveedor(lento).calcular(-0.18, -78.46, CENTRO).getMensaje());
        ClienteHttp caido = (url, espera) -> {
            throw new IOException("sin red");
        };
        assertEquals(AgenciasLogica.RUTA_NO_DISPONIBLE, new OsrmProveedor(caido).calcular(-0.18, -78.46, CENTRO).getMensaje());
    }
}
