package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.AgenciaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import java.math.BigDecimal;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

// revisado y aprobado por Marcos Escobar
/**
 * Lógica pura de «Agencias y rutas» (ECUD7 y ECUD8), la misma de js/agencias-logica.js de los
 * clientes web: sin vistas ni red, para probarla sin Android. La ubicación del usuario solo es un
 * parámetro: nunca va al servidor de EurekaBank.
 */
public final class AgenciasLogica {

    public static final String OSRM = "https://router.project-osrm.org/route/v1/driving/";
    public static final int MAX_RUTAS = 3;
    /** ECUD8: OSRM se espera como máximo 10 segundos. */
    public static final int TIEMPO_ESPERA_OSRM_MS = 10_000;

    public static final String SIN_UBICACION = "No se pudo obtener su ubicación";
    public static final String SIN_AGENCIAS = "No hay agencias disponibles";
    public static final String SIN_RESULTADOS = "No se encontraron agencias";
    public static final String COORDENADAS_INVALIDAS = "Ingrese coordenadas válidas";
    public static final String SIN_RUTA = "No se encontró una ruta hacia la agencia";
    public static final String RUTA_NO_DISPONIBLE = "No fue posible calcular la ruta, intente más tarde";
    public static final String ORIGEN_MANUAL = "Toque su punto de partida en el mapa o escriba su latitud y longitud";

    private static final double RADIO_TIERRA_KM = 6371;
    private static final Pattern NUMERO = Pattern.compile("^-?\\d+(\\.\\d+)?$");
    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");

    private AgenciasLogica() { }

    /** Números dentro de rango y distintos de 0, 0 (la misma regla del servidor). */
    public static boolean coordenadasValidas(Double lat, Double lon) {
        return lat != null && lon != null && !lat.isNaN() && !lon.isNaN() && !lat.isInfinite() && !lon.isInfinite()
                && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180 && !(lat == 0 && lon == 0);
    }

    /** Coordenada escrita ("-0,1807" o "-0.1807") como número; null si no lo es. */
    public static Double leerCoordenada(String texto) {
        String limpio = texto == null ? "" : texto.trim().replace(',', '.');
        return NUMERO.matcher(limpio).matches() ? Double.valueOf(limpio) : null;
    }

    /** Distancia en línea recta (Haversine) en km. */
    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** Minúsculas y sin tildes, para comparar búsquedas. */
    public static String normalizar(String texto) {
        String base = texto == null ? "" : texto;
        return MARCAS.matcher(Normalizer.normalize(base, Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static int comparar(String a, String b) {
        Collator collator = Collator.getInstance(new Locale("es"));
        return collator.compare(normalizar(a), normalizar(b));
    }

    /** Solo las agencias con coordenadas válidas (las demás no van al mapa ni a la lista). */
    public static List<Agencia> validas(List<Agencia> agencias) {
        List<Agencia> lista = new ArrayList<>();
        if (agencias == null) {
            return lista;
        }
        for (Agencia a : agencias) {
            if (a != null && a.getCodigo() != null && a.getLatitud() != null && a.getLongitud() != null
                    && coordenadasValidas(a.getLatitud().doubleValue(), a.getLongitud().doubleValue())) {
                lista.add(a);
            }
        }
        return lista;
    }

    /** ECUD7 paso 6: con distancia (km), de la más cercana a la más lejana. */
    public static List<AgenciaUbicada> ordenarPorDistancia(List<Agencia> agencias, double lat, double lon) {
        List<AgenciaUbicada> lista = new ArrayList<>();
        for (Agencia a : agencias) {
            lista.add(new AgenciaUbicada(a, distanciaKm(lat, lon, a.getLatitud().doubleValue(), a.getLongitud().doubleValue())));
        }
        Collections.sort(lista, (x, y) -> {
            int porDistancia = Double.compare(x.getDistanciaKm(), y.getDistanciaKm());
            return porDistancia != 0 ? porDistancia : comparar(x.getAgencia().getNombre(), y.getAgencia().getNombre());
        });
        return lista;
    }

    /** ECUD7 FA1: sin ubicación, por ciudad y nombre. */
    public static List<AgenciaUbicada> ordenarPorCiudad(List<Agencia> agencias) {
        List<AgenciaUbicada> lista = new ArrayList<>();
        for (Agencia a : agencias) {
            lista.add(new AgenciaUbicada(a, null));
        }
        Comparator<AgenciaUbicada> orden = (x, y) -> {
            int porCiudad = comparar(x.getAgencia().getCiudad(), y.getAgencia().getCiudad());
            return porCiudad != 0 ? porCiudad : comparar(x.getAgencia().getNombre(), y.getAgencia().getNombre());
        };
        Collections.sort(lista, orden);
        return lista;
    }

    /** ECUD7 paso 8: las que tienen el texto en la ciudad o el nombre (sin distinguir mayúsculas ni tildes). */
    public static List<AgenciaUbicada> filtrar(List<AgenciaUbicada> agencias, String texto) {
        String buscado = normalizar(texto);
        if (buscado.isEmpty()) {
            return new ArrayList<>(agencias);
        }
        List<AgenciaUbicada> lista = new ArrayList<>();
        for (AgenciaUbicada a : agencias) {
            if (normalizar(a.getAgencia().getNombre()).contains(buscado)
                    || normalizar(a.getAgencia().getCiudad()).contains(buscado)) {
                lista.add(a);
            }
        }
        return lista;
    }

    /** «850 m» o «3,4 km». */
    public static String formatoDistancia(Double km) {
        if (km == null || km.isNaN() || km.isInfinite()) {
            return "";
        }
        if (km < 1) {
            return Math.round(km * 1000) + " m";
        }
        return String.format(Locale.ROOT, "%.1f", km).replace('.', ',') + " km";
    }

    /** Segundos de OSRM como «7 min» o «1 h 5 min». */
    public static String formatoMinutos(double segundos) {
        long total = Math.max(1, Math.round(segundos / 60));
        return total < 60 ? total + " min" : (total / 60) + " h " + (total % 60) + " min";
    }

    /** ECUD8 paso 3: ruta en auto con alternativas; OSRM recibe longitud,latitud. */
    public static String urlRuta(double latOrigen, double lonOrigen, Agencia destino, String base) {
        return (base == null ? OSRM : base) + plano(lonOrigen) + "," + plano(latOrigen) + ";"
                + destino.getLongitud().toPlainString() + "," + destino.getLatitud().toPlainString()
                + "?alternatives=" + MAX_RUTAS + "&overview=full&steps=true&geometries=geojson";
    }

    private static String plano(double valor) {
        return BigDecimal.valueOf(valor).toPlainString();
    }

    /**
     * ECUD8 pasos 4 a 7: como máximo tres rutas; la más rápida es la «Recomendada».
     * @return null si OSRM respondió NoRoute o sin rutas usables.
     * @throws IllegalArgumentException si la respuesta no es de OSRM (código distinto de Ok).
     */
    public static ResumenRutas resumirRutas(JSONObject respuesta) {
        if (respuesta != null && "NoRoute".equals(respuesta.optString("code"))) {
            return null;
        }
        if (respuesta == null || !"Ok".equals(respuesta.optString("code")) || respuesta.optJSONArray("routes") == null) {
            throw new IllegalArgumentException(RUTA_NO_DISPONIBLE);
        }
        JSONArray routes = respuesta.optJSONArray("routes");
        List<Ruta> rutas = new ArrayList<>();
        for (int i = 0; i < routes.length() && rutas.size() < MAX_RUTAS; i++) {
            JSONObject r = routes.optJSONObject(i);
            if (r == null || r.optJSONObject("geometry") == null || !r.has("distance") || !r.has("duration")) {
                continue;
            }
            rutas.add(new Ruta(r.optDouble("distance"), r.optDouble("duration"), puntos(r.optJSONObject("geometry")), pasos(r)));
        }
        if (rutas.isEmpty()) {
            return null;
        }
        return new ResumenRutas(rutas, indiceMinimo(rutas, true), indiceMinimo(rutas, false));
    }

    private static int indiceMinimo(List<Ruta> rutas, boolean porDuracion) {
        int mejor = 0;
        for (int i = 1; i < rutas.size(); i++) {
            double actual = porDuracion ? rutas.get(i).getDuracionS() : rutas.get(i).getDistanciaM();
            double minimo = porDuracion ? rutas.get(mejor).getDuracionS() : rutas.get(mejor).getDistanciaM();
            if (actual < minimo) {
                mejor = i;
            }
        }
        return mejor;
    }

    /** «Ruta 1: 4,4 km · 7 min». */
    public static String etiquetaRuta(Ruta ruta, int indice) {
        double km = Math.round(ruta.getDistanciaM() / 100) / 10.0;
        return "Ruta " + (indice + 1) + ": " + String.format(Locale.ROOT, "%.1f", km).replace('.', ',') + " km · "
                + formatoMinutos(ruta.getDuracionS());
    }

    private static final Map<String, String> VERBOS = new HashMap<>();
    private static final Map<String, String> DIRECCIONES = new HashMap<>();

    static {
        VERBOS.put("turn", "Gire");
        VERBOS.put("new name", "Continúe");
        VERBOS.put("continue", "Continúe");
        VERBOS.put("merge", "Incorpórese");
        VERBOS.put("on ramp", "Tome la rampa");
        VERBOS.put("off ramp", "Salga por la rampa");
        VERBOS.put("fork", "En la bifurcación, siga");
        VERBOS.put("end of road", "Al final de la vía, gire");
        VERBOS.put("roundabout turn", "En la rotonda, gire");
        VERBOS.put("notification", "Continúe");
        VERBOS.put("use lane", "Continúe por el carril");
        DIRECCIONES.put("uturn", "en U");
        DIRECCIONES.put("sharp right", "fuertemente a la derecha");
        DIRECCIONES.put("right", "a la derecha");
        DIRECCIONES.put("slight right", "ligeramente a la derecha");
        DIRECCIONES.put("straight", "recto");
        DIRECCIONES.put("slight left", "ligeramente a la izquierda");
        DIRECCIONES.put("left", "a la izquierda");
        DIRECCIONES.put("sharp left", "fuertemente a la izquierda");
    }

    /** Una frase legible por paso de OSRM (ECUD8 paso 5). */
    public static String instruccion(JSONObject paso) {
        JSONObject m = paso != null && paso.optJSONObject("maneuver") != null ? paso.optJSONObject("maneuver") : new JSONObject();
        String tipo = m.optString("type");
        String modificador = m.optString("modifier");
        String nombre = paso != null ? paso.optString("name") : "";
        String via = nombre.isEmpty() ? "" : " por " + nombre;
        String frase;
        if ("depart".equals(tipo)) {
            frase = "Inicie el recorrido" + via;
        } else if ("arrive".equals(tipo)) {
            return "Llegue a la agencia";
        } else if ("roundabout".equals(tipo) || "rotary".equals(tipo) || "exit roundabout".equals(tipo)
                || "exit rotary".equals(tipo)) {
            frase = "En la rotonda, tome la " + (m.optInt("exit", 0) > 0 ? m.optInt("exit") + "ª " : "") + "salida" + via;
        } else if ("uturn".equals(modificador)) {
            frase = "Dé la vuelta en U" + via;
        } else if ("straight".equals(modificador)) {
            frase = "Siga recto" + via;
        } else {
            String direccion = DIRECCIONES.containsKey(modificador) ? " " + DIRECCIONES.get(modificador) : "";
            String verbo = VERBOS.containsKey(tipo) ? VERBOS.get(tipo) : "Continúe";
            frase = verbo + direccion + via;
        }
        double distancia = paso != null ? paso.optDouble("distance", 0) : 0;
        return distancia > 0 ? frase + " (" + formatoDistancia(distancia / 1000) + ")" : frase;
    }

    private static List<String> pasos(JSONObject ruta) {
        List<String> lista = new ArrayList<>();
        JSONArray tramos = ruta.optJSONArray("legs");
        for (int i = 0; tramos != null && i < tramos.length(); i++) {
            JSONArray pasos = tramos.optJSONObject(i) != null ? tramos.optJSONObject(i).optJSONArray("steps") : null;
            for (int j = 0; pasos != null && j < pasos.length(); j++) {
                lista.add(instruccion(pasos.optJSONObject(j)));
            }
        }
        return lista;
    }

    /** GeoJSON LineString ([longitud, latitud]) como {latitud, longitud}. */
    private static List<double[]> puntos(JSONObject geometria) {
        List<double[]> lista = new ArrayList<>();
        JSONArray coordenadas = geometria.optJSONArray("coordinates");
        for (int i = 0; coordenadas != null && i < coordenadas.length(); i++) {
            JSONArray punto = coordenadas.optJSONArray(i);
            if (punto != null && punto.length() >= 2) {
                lista.add(new double[] {punto.optDouble(1), punto.optDouble(0)});
            }
        }
        return lista;
    }
}
