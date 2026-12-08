package ec.edu.monster.integration;

/** The rates provider did not answer: timeout, network error, 5xx or unreadable answer. */
public class ServicioNoDisponibleException extends TasaCambioException {
  public ServicioNoDisponibleException(String message) {
    super(message, null);
  }

  public ServicioNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
