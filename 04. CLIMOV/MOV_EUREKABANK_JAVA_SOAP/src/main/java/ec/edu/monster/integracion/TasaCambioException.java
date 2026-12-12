package ec.edu.monster.integracion;

/** Error al obtener una tasa de cambio; el mensaje ya está listo para mostrarse. */
public class TasaCambioException extends RuntimeException {
    public TasaCambioException(String mensaje) {
        super(mensaje);
    }

    public TasaCambioException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
