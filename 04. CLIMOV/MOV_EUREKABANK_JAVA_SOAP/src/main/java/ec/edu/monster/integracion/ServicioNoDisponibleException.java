package ec.edu.monster.integracion;

/** El proveedor de tasas no respondió (timeout, 5xx, sin red o respuesta ilegible) y no hay respaldo. */
public class ServicioNoDisponibleException extends TasaCambioException {
    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public ServicioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
