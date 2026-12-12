package ec.edu.monster.integracion;

/**
 * Proveedor de tasas de cambio (taller: "Permitir agregar otros proveedores de tasas de cambio").
 * Frankfurter es una implementación; otro proveedor solo implementa esta interfaz.
 */
public interface ExchangeRateProvider {
    String MONEDA_BASE = "USD";
    String SERVICIO_NO_DISPONIBLE = "El servicio de tasas de cambio no está disponible, intente más tarde";

    /**
     * @throws MonedaNoSoportadaException  código inválido o rechazado por el proveedor
     * @throws ServicioNoDisponibleException el proveedor no respondió
     */
    TasaCambio obtenerTasa(String monedaDestino);
}
