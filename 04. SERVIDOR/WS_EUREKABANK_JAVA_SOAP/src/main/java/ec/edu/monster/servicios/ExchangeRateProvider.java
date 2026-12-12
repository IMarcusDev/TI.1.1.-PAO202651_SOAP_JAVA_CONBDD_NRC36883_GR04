package ec.edu.monster.servicios;

// revisado y aprobado por Marcos Escobar
/**
 * Fuente del tipo de cambio de USD a otra moneda (RQF-011, ECUD11). Es una interfaz para
 * que las pruebas usen un proveedor falso y no dependan de Frankfurter.
 */
public interface ExchangeRateProvider {
  String MONEDA_BASE = "USD";
  String PROVEEDOR = "Frankfurter";

  String TASA_NO_DISPONIBLE = "No fue posible obtener el tipo de cambio, intente más tarde";
  String MONEDA_NO_ADMITIDA = "Moneda no admitida";

  /**
   * Tasa de USD a la moneda pedida. Si no hay una tasa válida lanza una excepción con
   * TASA_NO_DISPONIBLE, o con MONEDA_NO_ADMITIDA si el proveedor no reconoce la moneda.
   */
  TasaCambio obtenerTasa(String moneda) throws Exception;
}
