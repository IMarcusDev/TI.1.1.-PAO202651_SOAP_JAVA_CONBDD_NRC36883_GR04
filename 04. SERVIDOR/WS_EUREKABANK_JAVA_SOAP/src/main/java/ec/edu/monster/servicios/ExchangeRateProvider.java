package ec.edu.monster.servicios;

// revisado y aprobado por Marcos Escobar
/**
 * Fuente del tipo de cambio entre dos monedas (RQF-011, ECUD11). Es una interfaz para que
 * las pruebas usen un proveedor falso y no dependan de Frankfurter.
 */
public interface ExchangeRateProvider {
  String PROVEEDOR = "Frankfurter";

  String TASA_NO_DISPONIBLE = "No fue posible obtener el tipo de cambio, intente más tarde";
  String MONEDA_NO_ADMITIDA = "Moneda no admitida";

  /**
   * Tasa de la moneda de origen a la de destino (revisado y aprobado por Marcos Escobar:
   * por par desde el mantenimiento multimoneda). Si no hay una tasa válida lanza una
   * excepción con TASA_NO_DISPONIBLE, o con MONEDA_NO_ADMITIDA si el proveedor no reconoce
   * alguna de las monedas.
   */
  TasaCambio obtenerTasa(String origen, String destino) throws Exception;
}
