package ec.edu.monster.pruebas.integracion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import ec.edu.monster.integracion.CachedExchangeRateProvider;
import ec.edu.monster.integracion.ClienteHttp;
import ec.edu.monster.integracion.ExchangeRateProvider;
import ec.edu.monster.integracion.FrankfurterProvider;
import ec.edu.monster.integracion.MonedaNoSoportadaException;
import ec.edu.monster.integracion.ServicioNoDisponibleException;
import ec.edu.monster.integracion.TasaCambio;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;

/** Mejoras del taller: tiempo de espera, reintentos limitados, caché con fecha, respaldo y proveedor intercambiable. */
public class ProveedoresTasaTest {

    private static final String JSON_EUR = "{\"date\":\"2026-12-08\",\"base\":\"USD\",\"quote\":\"EUR\",\"rate\":0.92288}";

    /** Devuelve en orden las respuestas o errores indicados y recuerda las URL pedidas. */
    private static final class HttpFalso implements ClienteHttp {
        final Deque<Object> respuestas = new ArrayDeque<>();
        final List<String> urls = new ArrayList<>();
        final List<Integer> tiempos = new ArrayList<>();

        HttpFalso devuelve(Object... elementos) {
            for (Object e : elementos) {
                respuestas.add(e);
            }
            return this;
        }

        @Override
        public Respuesta get(String url, int tiempoEsperaMs) throws IOException {
            urls.add(url);
            tiempos.add(tiempoEsperaMs);
            Object siguiente = respuestas.poll();
            if (siguiente instanceof IOException) {
                throw (IOException) siguiente;
            }
            return (Respuesta) siguiente;
        }
    }

    @Test
    public void frankfurter_leeLaTasaYLaFechaConTiempoDeEspera() {
        HttpFalso http = new HttpFalso().devuelve(new ClienteHttp.Respuesta(200, JSON_EUR));

        TasaCambio tasa = new FrankfurterProvider(http).obtenerTasa("eur");

        assertEquals(new BigDecimal("0.92288"), tasa.getTasa());
        assertEquals("2026-12-08", tasa.getFecha());
        assertEquals("https://api.frankfurter.dev/v2/rate/USD/EUR", http.urls.get(0));
        assertEquals(Integer.valueOf(FrankfurterProvider.TIEMPO_ESPERA_MS), http.tiempos.get(0));
    }

    @Test
    public void frankfurter_422_esMonedaNoSoportadaYNoReintenta() {
        HttpFalso http = new HttpFalso().devuelve(new ClienteHttp.Respuesta(422, "{}"));
        try {
            new FrankfurterProvider(http).obtenerTasa("ABC");
            fail();
        } catch (MonedaNoSoportadaException e) {
            assertEquals(1, http.urls.size());
        }
    }

    @Test
    public void frankfurter_codigoInvalido_noLlamaALaApi() {
        HttpFalso http = new HttpFalso();
        try {
            new FrankfurterProvider(http).obtenerTasa("EU1");
            fail();
        } catch (MonedaNoSoportadaException e) {
            assertTrue(http.urls.isEmpty());
        }
    }

    @Test
    public void frankfurter_reintentaUnaVezTrasUnTimeout() {
        HttpFalso http = new HttpFalso().devuelve(new SocketTimeoutException("timeout"),
                new ClienteHttp.Respuesta(200, JSON_EUR));

        assertEquals(new BigDecimal("0.92288"), new FrankfurterProvider(http).obtenerTasa("EUR").getTasa());
        assertEquals(2, http.urls.size());
    }

    @Test
    public void frankfurter_reintentosLimitados_luegoServicioNoDisponible() {
        HttpFalso http = new HttpFalso().devuelve(new ClienteHttp.Respuesta(503, ""), new ClienteHttp.Respuesta(503, ""),
                new ClienteHttp.Respuesta(200, JSON_EUR));
        try {
            new FrankfurterProvider(http).obtenerTasa("EUR");
            fail();
        } catch (ServicioNoDisponibleException e) {
            assertEquals(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE, e.getMessage());
            assertEquals(2, http.urls.size());
        }
    }

    @Test
    public void frankfurter_respuestaIlegible_esServicioNoDisponible() {
        HttpFalso http = new HttpFalso().devuelve(new ClienteHttp.Respuesta(200, "<html>"));
        try {
            new FrankfurterProvider(http).obtenerTasa("EUR");
            fail();
        } catch (ServicioNoDisponibleException e) {
            assertEquals(1, http.urls.size());
        }
    }

    @Test
    public void cache_dentroDeLaVigencia_noVuelveALlamarAlProveedor() {
        AtomicLong reloj = new AtomicLong(0);
        int[] llamadas = {0};
        ExchangeRateProvider proveedor = m -> {
            llamadas[0]++;
            return new TasaCambio("USD", m, BigDecimal.ONE, "2026-12-08", false);
        };
        CachedExchangeRateProvider cache = new CachedExchangeRateProvider(proveedor, 1000, reloj::get);

        cache.obtenerTasa("EUR");
        reloj.set(999);
        cache.obtenerTasa("eur");
        assertEquals(1, llamadas[0]);

        reloj.set(1000);
        cache.obtenerTasa("EUR");
        assertEquals(2, llamadas[0]);
    }

    @Test
    public void cache_respaldo_tasaVencidaSeMarcaDesactualizadaSiElProveedorFalla() {
        AtomicLong reloj = new AtomicLong(0);
        boolean[] caido = {false};
        ExchangeRateProvider proveedor = m -> {
            if (caido[0]) {
                throw new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE);
            }
            return new TasaCambio("USD", m, new BigDecimal("0.9"), "2026-12-08", false);
        };
        CachedExchangeRateProvider cache = new CachedExchangeRateProvider(proveedor, 1000, reloj::get);
        assertFalse(cache.obtenerTasa("EUR").isDesactualizada());

        caido[0] = true;
        reloj.set(5000);
        TasaCambio respaldo = cache.obtenerTasa("EUR");

        assertTrue(respaldo.isDesactualizada());
        assertEquals("2026-12-08", respaldo.getFecha());
    }

    @Test
    public void cache_sinRespaldo_propagaServicioNoDisponible() {
        ExchangeRateProvider caido = m -> {
            throw new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE);
        };
        try {
            new CachedExchangeRateProvider(caido, 1000, () -> 0).obtenerTasa("EUR");
            fail();
        } catch (ServicioNoDisponibleException e) {
            assertEquals(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE, e.getMessage());
        }
    }
}
