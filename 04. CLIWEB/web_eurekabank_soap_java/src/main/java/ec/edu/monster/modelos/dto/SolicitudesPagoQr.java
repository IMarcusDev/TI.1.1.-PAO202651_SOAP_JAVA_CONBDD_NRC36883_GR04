package ec.edu.monster.modelos.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.UUID;

/**
 * Payment requests of "Pagar con QR" kept in the session of a Cliente (S23).
 * Each scan opens one request; the idempotency key is generated here the first time the
 * confirmation needs it and is reused for that request until it is paid. A paid request is
 * closed with its receipt reference, so going Back can never render a new key for it.
 * Only the {@link #MAXIMO} most recent requests are kept (the oldest is dropped).
 * Serializable (Strings only) and thread-safe: one instance is stored once per session.
 */
public final class SolicitudesPagoQr implements Serializable {
  @Serial
  private static final long serialVersionUID = 1L;
  public static final int MAXIMO = 20;

  // Request id -> its state, in opening order
  private final LinkedHashMap<String, Solicitud> solicitudes = new LinkedHashMap<>();

  /** Opens a new request and returns its id. */
  public synchronized String abrir() {
    String id = UUID.randomUUID().toString();
    solicitudes.put(id, new Solicitud(null, null));
    Iterator<String> antiguas = solicitudes.keySet().iterator();
    while (solicitudes.size() > MAXIMO) {
      antiguas.next();
      antiguas.remove();
    }
    return id;
  }

  public synchronized boolean estaAbierta(String id) {
    Solicitud solicitud = buscar(id);
    return solicitud != null && solicitud.referencia() == null;
  }

  /** Key bound to an open request (generated once, then reused); null when not open. */
  public synchronized String clave(String id) {
    if (!estaAbierta(id)) {
      return null;
    }
    Solicitud solicitud = solicitudes.get(id);
    if (solicitud.clave() == null) {
      solicitud = new Solicitud(UUID.randomUUID().toString(), null);
      solicitudes.put(id, solicitud);
    }
    return solicitud.clave();
  }

  /** Receipt reference of a closed request; null when open or unknown. */
  public synchronized String referencia(String id) {
    Solicitud solicitud = buscar(id);
    return solicitud == null ? null : solicitud.referencia();
  }

  /** True only for an open request whose already issued key is exactly this one. */
  public synchronized boolean aceptaClave(String id, String clave) {
    Solicitud solicitud = buscar(id);
    return solicitud != null && solicitud.referencia() == null && solicitud.clave() != null
        && solicitud.clave().equals(clave);
  }

  /** Closes an open request after a successful payment; unknown ids are ignored. */
  public synchronized void cerrar(String id, String referencia) {
    Solicitud solicitud = buscar(id);
    if (solicitud != null) {
      solicitudes.put(id, new Solicitud(solicitud.clave(), Objects.requireNonNull(referencia)));
    }
  }

  private Solicitud buscar(String id) {
    return id == null ? null : solicitudes.get(id);
  }

  // Open while referencia is null
  private record Solicitud(String clave, String referencia) implements Serializable {
  }
}
