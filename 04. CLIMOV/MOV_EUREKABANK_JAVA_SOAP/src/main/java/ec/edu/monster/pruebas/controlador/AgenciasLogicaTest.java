package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.AgenciasLogica;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.AgenciaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

// revisado y aprobado por Marcos Escobar
/** Las mismas pruebas de js/agencias-logica.js de los clientes web (ECUD7 y ECUD8), sin red. */
public class AgenciasLogicaTest {

    private static final double LAT = -0.1807;
    private static final double LON = -78.4678;

    private static Agencia agencia(String codigo, String nombre, String ciudad, String lat, String lon) {
        return new Agencia(codigo, nombre, "Av. Amazonas", ciudad, "Pichincha", null, null, null, null,
                new BigDecimal(lat), new BigDecimal(lon), "ACTIVA");
    }

    private static final List<Agencia> AGENCIAS = Arrays.asList(
            agencia("AGE003", "Agencia Cumbayá", "Quito", "-0.2016", "-78.4324"),
            agencia("AGE001", "Agencia Centro", "Quito", "-0.2202", "-78.5123"),
            agencia("AGE004", "Agencia Malecón", "Guayaquil", "-2.1962", "-79.8862"),
            agencia("AGE002", "Agencia Norte", "Quito", "-0.1518", "-78.4841"),
            agencia("AGE009", "Sin coordenadas", "Quito", "0", "0"));

    private static List<String> codigos(List<AgenciaUbicada> lista) {
        List<String> codigos = new ArrayList<>();
        for (AgenciaUbicada a : lista) {
            codigos.add(a.getAgencia().getCodigo());
        }
        return codigos;
    }

    @Test
    public void haversine_quitoGuayaquilSonUnos270Km() {
        double km = AgenciasLogica.distanciaKm(LAT, LON, -2.1962, -79.8862);
        assertTrue(String.valueOf(km), km > 265 && km < 275);
        assertEquals(0, AgenciasLogica.distanciaKm(LAT, LON, LAT, LON), 0);
    }

    @Test
    public void agenciasConCoordenadasInvalidas_quedanFuera() {
        assertEquals(4, AgenciasLogica.validas(AGENCIAS).size());
        assertTrue(AgenciasLogica.validas(null).isEmpty());
    }

    @Test
    public void conUbicacion_deLaMasCercanaALaMasLejanaConDistancia() {
        List<AgenciaUbicada> lista = AgenciasLogica.ordenarPorDistancia(AgenciasLogica.validas(AGENCIAS), LAT, LON);

        assertEquals(Arrays.asList("AGE002", "AGE003", "AGE001", "AGE004"), codigos(lista));
        assertTrue(lista.get(0).getDistanciaKm() < lista.get(1).getDistanciaKm());
    }

    @Test
    public void sinUbicacion_porCiudadYNombre() {
        assertEquals(Arrays.asList("AGE004", "AGE001", "AGE003", "AGE002"),
                codigos(AgenciasLogica.ordenarPorCiudad(AgenciasLogica.validas(AGENCIAS))));
    }

    @Test
    public void busqueda_porCiudadONombreSinMayusculasNiTildes() {
        List<AgenciaUbicada> lista = AgenciasLogica.ordenarPorCiudad(AgenciasLogica.validas(AGENCIAS));

        assertEquals(Arrays.asList("AGE003"), codigos(AgenciasLogica.filtrar(lista, "cumbaya")));
        assertEquals(Arrays.asList("AGE004"), codigos(AgenciasLogica.filtrar(lista, "GUAYA")));
        assertEquals(4, AgenciasLogica.filtrar(lista, "  ").size());
        assertTrue(AgenciasLogica.filtrar(lista, "Cuenca").isEmpty());
    }

    @Test
    public void coordenadasEscritas_aceptanComaOPuntoYSeRevisan() {
        assertEquals(-0.1807, AgenciasLogica.leerCoordenada("-0,1807"), 0);
        assertNull(AgenciasLogica.leerCoordenada("abc"));
        assertTrue(AgenciasLogica.coordenadasValidas(-0.18, -78.46));
        assertFalse(AgenciasLogica.coordenadasValidas(91.0, 0.0));
        assertFalse(AgenciasLogica.coordenadasValidas(0.0, -181.0));
        assertFalse(AgenciasLogica.coordenadasValidas(0.0, 0.0));
        assertFalse(AgenciasLogica.coordenadasValidas(null, -78.0));
        assertEquals("Ingrese coordenadas válidas", AgenciasLogica.COORDENADAS_INVALIDAS);
    }

    @Test
    public void formatosDeDistanciaYTiempo() {
        assertEquals("850 m", AgenciasLogica.formatoDistancia(0.85));
        assertEquals("3,4 km", AgenciasLogica.formatoDistancia(3.44));
        assertEquals("", AgenciasLogica.formatoDistancia(null));
        assertEquals("7 min", AgenciasLogica.formatoMinutos(420));
        assertEquals("1 h 5 min", AgenciasLogica.formatoMinutos(3900));
    }

    @Test
    public void urlDeOsrm_vaLongitudLatitudYPideHastaTresRutas() {
        assertEquals("https://router.project-osrm.org/route/v1/driving/-78.4678,-0.1807;-78.5123,-0.2202"
                + "?alternatives=3&overview=full&steps=true&geometries=geojson",
                AgenciasLogica.urlRuta(LAT, LON, AGENCIAS.get(1), null));
    }

    static JSONObject ruta(double distancia, double duracion) throws Exception {
        JSONObject geometria = new JSONObject().put("type", "LineString").put("coordinates",
                new JSONArray().put(new JSONArray().put(-78.46).put(-0.18)).put(new JSONArray().put(-78.51).put(-0.22)));
        JSONArray pasos = new JSONArray()
                .put(new JSONObject().put("maneuver", new JSONObject().put("type", "depart")).put("name", "Av. Amazonas").put("distance", 1200))
                .put(new JSONObject().put("maneuver", new JSONObject().put("type", "turn").put("modifier", "left")).put("name", "Av. Colón").put("distance", 300))
                .put(new JSONObject().put("maneuver", new JSONObject().put("type", "arrive")).put("name", "").put("distance", 0));
        return new JSONObject().put("distance", distancia).put("duration", duracion).put("geometry", geometria)
                .put("legs", new JSONArray().put(new JSONObject().put("steps", pasos)));
    }

    static JSONObject osrm(JSONObject... rutas) throws Exception {
        JSONArray lista = new JSONArray();
        for (JSONObject r : rutas) {
            lista.put(r);
        }
        return new JSONObject().put("code", "Ok").put("routes", lista);
    }

    @Test
    public void laMasRapidaEsLaRecomendadaYLaMasCortaPuedeSerOtra() throws Exception {
        ResumenRutas r = AgenciasLogica.resumirRutas(osrm(ruta(5200, 900), ruta(4400, 720), ruta(3900, 960), ruta(9000, 2000)));

        assertEquals(3, r.getRutas().size());
        assertEquals(1, r.getRecomendada());
        assertEquals(2, r.getMasCorta());
        assertEquals("Ruta 2: 4,4 km · 12 min", AgenciasLogica.etiquetaRuta(r.getRutas().get(1), 1));
        assertEquals(Arrays.asList("Inicie el recorrido por Av. Amazonas (1,2 km)",
                "Gire a la izquierda por Av. Colón (300 m)", "Llegue a la agencia"), r.getRutas().get(0).getPasos());
        assertEquals(-0.18, r.getRutas().get(0).getPuntos().get(0)[0], 0);
    }

    @Test
    public void unaSolaRuta_esLaRecomendada() throws Exception {
        ResumenRutas r = AgenciasLogica.resumirRutas(osrm(ruta(4400, 720)));

        assertEquals(1, r.getRutas().size());
        assertEquals(0, r.getRecomendada());
        assertEquals(0, r.getMasCorta());
    }

    @Test
    public void sinRutaPorCarreteraYErroresDeOsrmSeDistinguen() throws Exception {
        assertNull(AgenciasLogica.resumirRutas(new JSONObject().put("code", "NoRoute")));
        assertNull(AgenciasLogica.resumirRutas(osrm()));
        try {
            AgenciasLogica.resumirRutas(new JSONObject().put("code", "InvalidQuery"));
            throw new AssertionError("debía fallar");
        } catch (IllegalArgumentException e) {
            assertEquals("No fue posible calcular la ruta, intente más tarde", e.getMessage());
        }
        assertEquals("No se encontró una ruta hacia la agencia", AgenciasLogica.SIN_RUTA);
    }

    @Test
    public void rotondaDiceLaSalida() throws Exception {
        assertEquals("En la rotonda, tome la 2ª salida por Av. 6 de Diciembre", AgenciasLogica.instruccion(
                new JSONObject().put("maneuver", new JSONObject().put("type", "roundabout").put("exit", 2))
                        .put("name", "Av. 6 de Diciembre").put("distance", 0)));
    }

    @Test
    public void rectoYVueltaEnUSeLeenNatural() throws Exception {
        assertEquals("Siga recto (77 m)", AgenciasLogica.instruccion(new JSONObject()
                .put("maneuver", new JSONObject().put("type", "turn").put("modifier", "straight")).put("name", "").put("distance", 77)));
        assertEquals("Dé la vuelta en U por Av. 6 de Diciembre (18 m)", AgenciasLogica.instruccion(new JSONObject()
                .put("maneuver", new JSONObject().put("type", "continue").put("modifier", "uturn"))
                .put("name", "Av. 6 de Diciembre").put("distance", 18)));
    }

    @Test
    public void controlador_ordenaFiltraYNoCalculaRutasSinOrigenValido() {
        AgenciaControlador controlador = new AgenciaControlador(null, (lat, lon, destino) -> {
            throw new AssertionError("no debía llamar a OSRM");
        }, Sesiones.sinSesion());

        assertEquals(Arrays.asList("AGE002", "AGE003", "AGE001"), codigos(controlador.ordenar(AGENCIAS, LAT, LON, "quito")));
        assertEquals("AGE004", controlador.ordenar(AGENCIAS, null, null, "").get(0).getAgencia().getCodigo());
        assertEquals("Ingrese coordenadas válidas", controlador.calcularRutas(0.0, 0.0, AGENCIAS.get(0)).getMensaje());
    }
}
