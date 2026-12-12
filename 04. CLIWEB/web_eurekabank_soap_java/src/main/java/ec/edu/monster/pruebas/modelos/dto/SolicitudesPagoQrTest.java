package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Payment requests of "Pagar con QR" kept in the session (S23): one key per scan, closed once paid. */
class SolicitudesPagoQrTest {
  private static final String UUID_REGEX =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

  private final SolicitudesPagoQr solicitudes = new SolicitudesPagoQr();

  @Test
  void aNewRequestIsOpenAndBindsOneKey() {
    String id = solicitudes.abrir();

    assertTrue(id.matches(UUID_REGEX), id);
    assertTrue(solicitudes.estaAbierta(id));
    String clave = solicitudes.clave(id);
    assertTrue(clave.matches(UUID_REGEX), clave);
    assertNotEquals(id, clave);
    assertEquals(clave, solicitudes.clave(id));
    assertTrue(solicitudes.aceptaClave(id, clave));
    assertNull(solicitudes.referencia(id));
  }

  @Test
  void eachRequestHasItsOwnIdAndKey() {
    String a = solicitudes.abrir();
    String b = solicitudes.abrir();

    assertNotEquals(a, b);
    assertNotEquals(solicitudes.clave(a), solicitudes.clave(b));
    assertFalse(solicitudes.aceptaClave(a, solicitudes.clave(b)));
  }

  @Test
  void aKeyIsOnlyAcceptedOnceIssued() {
    String id = solicitudes.abrir();

    assertFalse(solicitudes.aceptaClave(id, ""));
    assertFalse(solicitudes.aceptaClave(id, null));
  }

  @Test
  void aClosedRequestKeepsItsReferenceAndRejectsItsKey() {
    String id = solicitudes.abrir();
    String clave = solicitudes.clave(id);

    solicitudes.cerrar(id, "PQR-20261208-00000021");

    assertFalse(solicitudes.estaAbierta(id));
    assertEquals("PQR-20261208-00000021", solicitudes.referencia(id));
    assertNull(solicitudes.clave(id));
    assertFalse(solicitudes.aceptaClave(id, clave));
  }

  @Test
  void unknownRequestsAreNeitherOpenNorClosed() {
    for (String id : new String[] {null, "", "no-existe"}) {
      assertFalse(solicitudes.estaAbierta(id));
      assertNull(solicitudes.clave(id));
      assertNull(solicitudes.referencia(id));
      assertFalse(solicitudes.aceptaClave(id, "x"));
    }
    solicitudes.cerrar("no-existe", "PQR-1");
    assertNull(solicitudes.referencia("no-existe"));
  }

  @Test
  void onlyTheMostRecentRequestsAreKept() {
    List<String> ids = new ArrayList<>();
    for (int i = 0; i < SolicitudesPagoQr.MAXIMO + 1; i++) {
      ids.add(solicitudes.abrir());
    }

    assertEquals(20, SolicitudesPagoQr.MAXIMO);
    assertFalse(solicitudes.estaAbierta(ids.get(0)));
    assertNull(solicitudes.clave(ids.get(0)));
    for (String id : ids.subList(1, ids.size())) {
      assertTrue(solicitudes.estaAbierta(id));
    }
  }

  @Test
  void itCanBeStoredInASerializedSession() throws Exception {
    String id = solicitudes.abrir();
    String clave = solicitudes.clave(id);
    String cerrada = solicitudes.abrir();
    solicitudes.cerrar(cerrada, "PQR-1");

    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(solicitudes);
    }
    SolicitudesPagoQr copia;
    try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      copia = (SolicitudesPagoQr) in.readObject();
    }

    assertTrue(copia.aceptaClave(id, clave));
    assertEquals("PQR-1", copia.referencia(cerrada));
  }
}
