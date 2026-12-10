package ec.edu.monster.integracion;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Frankfurter: GET {base}/rate/USD/EUR -> {"date":"2026-12-08","base":"USD","quote":"EUR","rate":0.92288}.
 * Moneda inválida -> HTTP 422. Tiempo de espera controlado y un reintento limitado ante fallos de red o 5xx.
 */
public class FrankfurterProvider implements ExchangeRateProvider {

    public static final String URL_BASE = "https://api.frankfurter.dev/v2";
    public static final int TIEMPO_ESPERA_MS = 5000;
    static final int REINTENTOS = 1;
    private static final Pattern CODIGO = Pattern.compile("[A-Z]{3}");

    private final ClienteHttp http;
    private final String urlBase;
    private final int tiempoEsperaMs;

    public FrankfurterProvider(ClienteHttp http) {
        this(http, URL_BASE, TIEMPO_ESPERA_MS);
    }

    public FrankfurterProvider(ClienteHttp http, String urlBase, int tiempoEsperaMs) {
        this.http = http;
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        this.tiempoEsperaMs = tiempoEsperaMs;
    }

    @Override
    public TasaCambio obtenerTasa(String monedaDestino) {
        String moneda = monedaDestino == null ? "" : monedaDestino.trim().toUpperCase(Locale.ROOT);
        if (!CODIGO.matcher(moneda).matches()) {
            throw new MonedaNoSoportadaException(monedaDestino == null ? "" : monedaDestino.trim());
        }
        String url = urlBase + "/rate/" + MONEDA_BASE + "/" + moneda;

        ServicioNoDisponibleException ultimoError = null;
        for (int intento = 0; intento <= REINTENTOS; intento++) {
            try {
                ClienteHttp.Respuesta respuesta = http.get(url, tiempoEsperaMs);
                int estado = respuesta.getEstado();
                if (estado == 200) {
                    return leer(respuesta.getCuerpo(), moneda);
                }
                if (estado >= 400 && estado < 500) {
                    throw new MonedaNoSoportadaException(moneda);
                }
                ultimoError = new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE);
            } catch (IOException e) {
                ultimoError = new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
            }
        }
        throw ultimoError;
    }

    private static TasaCambio leer(String cuerpo, String moneda) {
        try {
            JSONObject json = new JSONObject(cuerpo);
            BigDecimal tasa = new BigDecimal(json.get("rate").toString());
            String fecha = json.getString("date");
            return new TasaCambio(json.optString("base", MONEDA_BASE), json.optString("quote", moneda),
                    tasa, fecha, false);
        } catch (JSONException | NumberFormatException | NullPointerException e) {
            throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
        }
    }
}
