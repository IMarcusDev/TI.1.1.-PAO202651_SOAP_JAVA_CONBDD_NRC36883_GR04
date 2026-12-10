package ec.edu.monster.integracion;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Caché de tasas con vigencia (ttlMs) delante de otro proveedor. Si el proveedor no responde y hay
 * una tasa guardada (aunque vencida), la devuelve marcada como desactualizada: mecanismo de respaldo.
 */
public class CachedExchangeRateProvider implements ExchangeRateProvider {

    public static final long TTL_MS = 30L * 60L * 1000L;

    private final ExchangeRateProvider delegado;
    private final long ttlMs;
    private final LongSupplier reloj;
    private final Map<String, Entrada> cache = new ConcurrentHashMap<>();

    private static final class Entrada {
        final TasaCambio tasa;
        final long obtenida;

        Entrada(TasaCambio tasa, long obtenida) {
            this.tasa = tasa;
            this.obtenida = obtenida;
        }
    }

    public CachedExchangeRateProvider(ExchangeRateProvider delegado, long ttlMs, LongSupplier reloj) {
        this.delegado = delegado;
        this.ttlMs = ttlMs;
        this.reloj = reloj;
    }

    @Override
    public TasaCambio obtenerTasa(String monedaDestino) {
        String clave = monedaDestino == null ? "" : monedaDestino.trim().toUpperCase(Locale.ROOT);
        long ahora = reloj.getAsLong();
        Entrada entrada = cache.get(clave);
        if (entrada != null && ahora < entrada.obtenida + ttlMs) {
            return entrada.tasa;
        }
        try {
            TasaCambio tasa = delegado.obtenerTasa(clave);
            cache.put(clave, new Entrada(tasa, ahora));
            return tasa;
        } catch (ServicioNoDisponibleException e) {
            if (entrada != null) {
                return entrada.tasa.comoDesactualizada();
            }
            throw new ServicioNoDisponibleException(SERVICIO_NO_DISPONIBLE, e);
        }
    }
}
