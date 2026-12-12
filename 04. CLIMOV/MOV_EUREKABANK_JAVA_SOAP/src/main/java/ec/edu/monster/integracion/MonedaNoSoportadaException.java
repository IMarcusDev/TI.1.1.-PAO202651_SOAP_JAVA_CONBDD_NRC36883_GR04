package ec.edu.monster.integracion;

/** La moneda no es un código ISO de 3 letras ofrecido, o el proveedor la rechazó (HTTP 4xx, p. ej. 422). */
public class MonedaNoSoportadaException extends TasaCambioException {
    public MonedaNoSoportadaException(String moneda) {
        super("La moneda " + moneda + " no está disponible para la conversión");
    }
}
