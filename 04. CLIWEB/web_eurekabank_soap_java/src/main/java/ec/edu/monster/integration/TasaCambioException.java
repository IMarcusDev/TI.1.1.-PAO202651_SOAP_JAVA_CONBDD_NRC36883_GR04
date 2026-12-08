package ec.edu.monster.integration;

/** Base of the exchange rate failures; the message is ready to show to the user. */
public abstract class TasaCambioException extends RuntimeException {
  protected TasaCambioException(String message, Throwable cause) {
    super(message, cause);
  }
}
