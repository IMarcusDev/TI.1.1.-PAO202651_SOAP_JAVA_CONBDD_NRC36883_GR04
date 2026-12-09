package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Agencia;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class AgenciaControllerTest {
  private static final BigDecimal LAT = new BigDecimal("-0.2201640");
  private static final BigDecimal LON = new BigDecimal("-78.5123270");

  private static void assertMensaje(String esperado, Executable accion) {
    Exception e = assertThrows(Exception.class, accion);
    assertEquals(esperado, e.getMessage());
  }

  private static Agencia agencia(String codigo, String estado, String latitud, String longitud) {
    return new Agencia(
      1, codigo, "Agencia " + codigo, "Av. 10 de Agosto", "Quito", "Pichincha", "022000000", null,
      latitud == null ? null : new BigDecimal(latitud), longitud == null ? null : new BigDecimal(longitud),
      "Lunes a viernes 09:00-17:00", "Depósitos, retiros", estado, "E0000001", LocalDateTime.of(2026, 12, 8, 10, 0)
    );
  }

  private static void validar(
    String codigo, String nombre, String direccion, String ciudad, String provincia, String telefono, String correo,
    BigDecimal latitud, BigDecimal longitud, String horario, String servicios
  ) throws Exception {
    AgenciaController.validarDatosAgencia(
      codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud, longitud, horario, servicios
    );
  }

  private static void validarCon(String codigo, String correo) throws Exception {
    validar(codigo, "Centro", "Av. Amazonas", "Quito", "Pichincha", null, correo, LAT, LON, null, null);
  }

  // --- Coordenadas (MAP12)

  @Test
  void coordenadasDeQuitoSonValidas() {
    assertTrue(AgenciaController.coordenadasValidas(LAT, LON));
  }

  @Test
  void limitesDeLasCoordenadasSonValidos() {
    assertTrue(AgenciaController.coordenadasValidas(new BigDecimal("90"), new BigDecimal("180")));
    assertTrue(AgenciaController.coordenadasValidas(new BigDecimal("-90"), new BigDecimal("-180")));
  }

  @Test
  void latitudFueraDeRangoEsInvalida() {
    assertFalse(AgenciaController.coordenadasValidas(new BigDecimal("90.0000001"), LON));
    assertFalse(AgenciaController.coordenadasValidas(new BigDecimal("-91"), LON));
  }

  @Test
  void longitudFueraDeRangoEsInvalida() {
    assertFalse(AgenciaController.coordenadasValidas(LAT, new BigDecimal("180.0000001")));
    assertFalse(AgenciaController.coordenadasValidas(LAT, new BigDecimal("-181")));
  }

  @Test
  void ceroCeroEsInvalido() {
    assertFalse(AgenciaController.coordenadasValidas(new BigDecimal("0.0000000"), BigDecimal.ZERO));
  }

  @Test
  void unaSolaCoordenadaEnCeroEsValida() {
    assertTrue(AgenciaController.coordenadasValidas(BigDecimal.ZERO, LON));
    assertTrue(AgenciaController.coordenadasValidas(LAT, BigDecimal.ZERO));
  }

  @Test
  void coordenadasNulasSonInvalidas() {
    assertFalse(AgenciaController.coordenadasValidas(null, LON));
    assertFalse(AgenciaController.coordenadasValidas(LAT, null));
  }

  @Test
  void validarCoordenadasDaUnMensajeClaro() {
    assertMensaje(AgenciaController.LATITUD_INVALIDA,
      () -> AgenciaController.validarCoordenadas(new BigDecimal("-90.5"), LON));
    assertMensaje(AgenciaController.LONGITUD_INVALIDA,
      () -> AgenciaController.validarCoordenadas(LAT, new BigDecimal("200")));
    assertMensaje(AgenciaController.COORDENADAS_CERO,
      () -> AgenciaController.validarCoordenadas(BigDecimal.ZERO, BigDecimal.ZERO));
    assertMensaje(String.format(AgenciaController.CAMPO_OBLIGATORIO, "latitud"),
      () -> AgenciaController.validarCoordenadas(null, LON));
    assertMensaje(String.format(AgenciaController.CAMPO_OBLIGATORIO, "longitud"),
      () -> AgenciaController.validarCoordenadas(LAT, null));
    assertDoesNotThrow(() -> AgenciaController.validarCoordenadas(LAT, LON));
  }

  @Test
  void mensajesDeCoordenadasEnEspanol() {
    assertEquals("La latitud debe estar entre -90 y 90", AgenciaController.LATITUD_INVALIDA);
    assertEquals("La longitud debe estar entre -180 y 180", AgenciaController.LONGITUD_INVALIDA);
    assertEquals("Las coordenadas no pueden ser 0, 0", AgenciaController.COORDENADAS_CERO);
  }

  @Test
  void masDeSieteDecimalesSeRechaza() {
    assertMensaje(String.format(AgenciaController.DECIMALES_INVALIDOS, "latitud"),
      () -> AgenciaController.validarCoordenadas(new BigDecimal("-0.22016401"), LON));
    assertMensaje(String.format(AgenciaController.DECIMALES_INVALIDOS, "longitud"),
      () -> AgenciaController.validarCoordenadas(LAT, new BigDecimal("-78.51232701")));
    // Ceros a la derecha no cuentan como decimales.
    assertDoesNotThrow(() -> AgenciaController.validarCoordenadas(new BigDecimal("-0.220164000"), LON));
  }

  // --- Código y datos de la agencia

  @Test
  void codigoConFormatoAgeYTresDigitos() throws Exception {
    assertEquals("AGE001", AgenciaController.normalizarCodigo("AGE001"));
    assertEquals("AGE010", AgenciaController.normalizarCodigo("  age010 "));
  }

  @Test
  void codigoConOtroFormatoSeRechaza() {
    for (String codigo : new String[] { "AGE01", "AGE0001", "AG001", "XYZ001", "AGE-01", "AGEABC" })
      assertMensaje(AgenciaController.CODIGO_INVALIDO, () -> AgenciaController.normalizarCodigo(codigo));
    assertEquals(
      "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)",
      AgenciaController.CODIGO_INVALIDO
    );
  }

  @Test
  void codigoVacioEsObligatorio() {
    assertMensaje(String.format(AgenciaController.CAMPO_OBLIGATORIO, "código"),
      () -> AgenciaController.normalizarCodigo("  "));
    assertMensaje(String.format(AgenciaController.CAMPO_OBLIGATORIO, "código"),
      () -> AgenciaController.normalizarCodigo(null));
  }

  @Test
  void datosCompletosSonValidos() {
    assertDoesNotThrow(() -> validar(
      "AGE007", "Agencia Cuenca", "Av. Solano y Remigio Crespo", "Cuenca", "Azuay", "072800000",
      "cuenca@eurekabank.ec", new BigDecimal("-2.9001285"), new BigDecimal("-79.0058965"),
      "Lunes a viernes 09:00-17:00", "Depósitos, retiros"
    ));
  }

  @Test
  void camposObligatorios() {
    String obligatorio = AgenciaController.CAMPO_OBLIGATORIO;
    assertMensaje(String.format(obligatorio, "nombre"),
      () -> validar("AGE007", " ", "Dir", "Quito", "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(obligatorio, "dirección"),
      () -> validar("AGE007", "Centro", null, "Quito", "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(obligatorio, "ciudad"),
      () -> validar("AGE007", "Centro", "Dir", "", "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(obligatorio, "provincia"),
      () -> validar("AGE007", "Centro", "Dir", "Quito", null, null, null, LAT, LON, null, null));
    assertMensaje(String.format(obligatorio, "latitud"),
      () -> validar("AGE007", "Centro", "Dir", "Quito", "Pichincha", null, null, null, LON, null, null));
    assertEquals("El campo %s es obligatorio", obligatorio);
  }

  @Test
  void camposDemasiadoLargos() {
    String largo = AgenciaController.CAMPO_LARGO;
    assertMensaje(String.format(largo, "nombre", 100),
      () -> validar("AGE007", "x".repeat(101), "Dir", "Quito", "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(largo, "dirección", 200),
      () -> validar("AGE007", "Centro", "x".repeat(201), "Quito", "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(largo, "ciudad", 80),
      () -> validar("AGE007", "Centro", "Dir", "x".repeat(81), "Pichincha", null, null, LAT, LON, null, null));
    assertMensaje(String.format(largo, "provincia", 80),
      () -> validar("AGE007", "Centro", "Dir", "Quito", "x".repeat(81), null, null, LAT, LON, null, null));
    assertMensaje(String.format(largo, "teléfono", 20),
      () -> validar("AGE007", "Centro", "Dir", "Quito", "Pichincha", "1".repeat(21), null, LAT, LON, null, null));
    assertMensaje(String.format(largo, "horario", 150),
      () -> validar("AGE007", "Centro", "Dir", "Quito", "Pichincha", null, null, LAT, LON, "x".repeat(151), null));
    assertMensaje(String.format(largo, "servicios", 500),
      () -> validar("AGE007", "Centro", "Dir", "Quito", "Pichincha", null, null, LAT, LON, null, "x".repeat(501)));
    assertDoesNotThrow(
      () -> validar("AGE007", "x".repeat(100), "Dir", "Quito", "Pichincha", null, null, LAT, LON, null, "x".repeat(500))
    );
    assertEquals("El campo %s supera los %d caracteres", largo);
  }

  @Test
  void correoOpcionalPeroConFormato() {
    assertDoesNotThrow(() -> validarCon("AGE007", null));
    assertDoesNotThrow(() -> validarCon("AGE007", " "));
    assertDoesNotThrow(() -> validarCon("AGE007", "centro@eurekabank.ec"));
    assertMensaje(AgenciaController.CORREO_INVALIDO, () -> validarCon("AGE007", "centro-eurekabank.ec"));
    assertMensaje(String.format(AgenciaController.CAMPO_LARGO, "correo", 120),
      () -> validarCon("AGE007", "a".repeat(111) + "@eureka.ec"));
    assertEquals("El correo electrónico no es válido", AgenciaController.CORREO_INVALIDO);
  }

  @Test
  void validarDatosRevisaCodigoYCoordenadas() {
    assertMensaje(AgenciaController.CODIGO_INVALIDO, () -> validarCon("SUC001", null));
    assertMensaje(AgenciaController.LATITUD_INVALIDA,
      () -> validar("AGE007", "Centro", "Dir", "Quito", "Pichincha", null, null, new BigDecimal("95"), LON, null, null));
  }

  // --- Estado

  @Test
  void estadosPermitidos() throws Exception {
    assertEquals(Agencia.ACTIVA, AgenciaController.normalizarEstado("ACTIVA"));
    assertEquals(Agencia.INACTIVA, AgenciaController.normalizarEstado(" inactiva "));
  }

  @Test
  void estadoDesconocidoSeRechaza() {
    for (String estado : new String[] { null, "", "ACTIVO", "BORRADA" })
      assertMensaje(AgenciaController.ESTADO_INVALIDO, () -> AgenciaController.normalizarEstado(estado));
    assertEquals("El estado debe ser ACTIVA o INACTIVA", AgenciaController.ESTADO_INVALIDO);
  }

  @Test
  void mensajesDeAgencia() {
    assertEquals("El código de agencia ya existe", AgenciaController.CODIGO_DUPLICADO);
    assertEquals("La agencia no existe", AgenciaController.AGENCIA_NO_EXISTE);
  }

  // --- Agencias visibles en el mapa (MAP02, MAP04, MAP12)

  @Test
  void soloAgenciasActivasConCoordenadasValidas() {
    List<Agencia> visibles = AgenciaController.agenciasVisibles(List.of(
      agencia("AGE001", Agencia.ACTIVA, "-0.2201640", "-78.5123270"),
      agencia("AGE002", Agencia.INACTIVA, "-0.1518200", "-78.4841200"),
      agencia("AGE003", Agencia.ACTIVA, "0", "0"),
      agencia("AGE004", Agencia.ACTIVA, "95", "-78.4"),
      agencia("AGE005", Agencia.ACTIVA, null, "-78.4"),
      agencia("AGE006", Agencia.ACTIVA, "-2.1709979", "-79.9223592")
    ));

    assertEquals(List.of("AGE001", "AGE006"), visibles.stream().map(Agencia::codigo).toList());
  }

  @Test
  void agenciaConCoordenadasInvalidasSeRegistraEnElLogSinCoordenadas() {
    Logger logger = Logger.getLogger(AgenciaController.class.getName());
    List<LogRecord> registros = new ArrayList<>();
    Handler handler = new Handler() {
      @Override
      public void publish(LogRecord record) {
        registros.add(record);
      }

      @Override
      public void flush() {
      }

      @Override
      public void close() {
      }
    };
    logger.addHandler(handler);
    try {
      AgenciaController.agenciasVisibles(List.of(
        agencia("AGE001", Agencia.ACTIVA, "-0.2201640", "-78.5123270"),
        agencia("AGE004", Agencia.ACTIVA, "95.1234567", "-78.4")
      ));
    } finally {
      logger.removeHandler(handler);
    }

    assertEquals(1, registros.size());
    String mensaje = registros.get(0).getMessage();
    assertTrue(mensaje.contains("AGE004"), mensaje);
    assertFalse(mensaje.contains("95.1234567"), mensaje);
  }

  @Test
  void agenciaInactivaNoSeRegistraComoProblema() {
    Logger logger = Logger.getLogger(AgenciaController.class.getName());
    List<LogRecord> registros = new ArrayList<>();
    Handler handler = new Handler() {
      @Override
      public void publish(LogRecord record) {
        registros.add(record);
      }

      @Override
      public void flush() {
      }

      @Override
      public void close() {
      }
    };
    logger.addHandler(handler);
    try {
      List<Agencia> visibles = AgenciaController.agenciasVisibles(
        List.of(agencia("AGE009", Agencia.INACTIVA, "0", "0"))
      );
      assertTrue(visibles.isEmpty());
    } finally {
      logger.removeHandler(handler);
    }

    assertTrue(registros.isEmpty());
  }
}
