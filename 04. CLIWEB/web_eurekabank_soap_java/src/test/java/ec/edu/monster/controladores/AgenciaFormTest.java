package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Agency registration form: same rules as the server, every problem reported at once. */
class AgenciaFormTest {

  private static AgenciaForm form(String codigo, String latitud, String longitud) {
    return new AgenciaForm(codigo, "Agencia Valle", "Av. Ilaló 1234", "Sangolquí", "Pichincha",
        "022111222", "valle@eurekabank.ec", latitud, longitud, "Lunes a viernes", "Depósitos");
  }

  @Test
  void validFormKeepsTrimmedValuesAndParsesTheCoordinates() {
    AgenciaForm f = new AgenciaForm(" age006 ", " Agencia Valle ", " Av. Ilaló 1234 ", " Sangolquí ",
        " Pichincha ", " 022111222 ", " valle@eurekabank.ec ", " -0.2920000 ", "-78,459", " L-V ", " Depósitos ");

    assertTrue(f.isValido(), f.getErrores().toString());
    assertEquals("AGE006", f.getCodigo());
    assertEquals("Agencia Valle", f.getNombre());
    assertEquals("Av. Ilaló 1234", f.getDireccion());
    assertEquals("Sangolquí", f.getCiudad());
    assertEquals("Pichincha", f.getProvincia());
    assertEquals("022111222", f.getTelefono());
    assertEquals("valle@eurekabank.ec", f.getCorreo());
    assertEquals(new BigDecimal("-0.2920000"), f.getLatitud());
    assertEquals(new BigDecimal("-78.459"), f.getLongitud());
    assertEquals("L-V", f.getHorario());
    assertEquals("Depósitos", f.getServicios());
    assertEquals("age006", f.getValores().get("codigo"));
    assertEquals("-78,459", f.getValores().get("longitud"));
  }

  @Test
  void optionalFieldsMayBeEmpty() {
    AgenciaForm f = new AgenciaForm("AGE006", "Agencia", "Dir", "Quito", "Pichincha", null, "",
        "-0.22", "-78.51", null, " ");

    assertTrue(f.isValido(), f.getErrores().toString());
    assertEquals("", f.getTelefono());
    assertEquals("", f.getCorreo());
    assertEquals("", f.getHorario());
    assertEquals("", f.getServicios());
  }

  @Test
  void requiredFieldsAreReportedTogether() {
    AgenciaForm f = new AgenciaForm(" ", "", null, " ", "", "", "", "", null, "", "");

    assertFalse(f.isValido());
    assertEquals(Map.of(
        "codigo", "Ingrese el código de la agencia",
        "nombre", "Ingrese el nombre de la agencia",
        "direccion", "Ingrese la dirección",
        "ciudad", "Ingrese la ciudad",
        "provincia", "Ingrese la provincia",
        "latitud", "Ingrese la latitud",
        "longitud", "Ingrese la longitud"), f.getErrores());
    assertNull(f.getLatitud());
    assertNull(f.getLongitud());
  }

  @ParameterizedTest
  @ValueSource(strings = {"AGE01", "AGE0001", "AG001", "XYZ001", "AGE 01", "001"})
  void codeMustBeAgeAndThreeDigits(String codigo) {
    AgenciaForm f = form(codigo, "-0.22", "-78.51");

    assertEquals(Map.of("codigo",
        "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)"),
        f.getErrores());
  }

  @Test
  void textLimitsMatchTheServer() {
    AgenciaForm f = new AgenciaForm("AGE006", "n".repeat(101), "d".repeat(201), "c".repeat(81),
        "p".repeat(81), "t".repeat(21), "a@b.co" + "x".repeat(115), "-0.22", "-78.51",
        "h".repeat(151), "s".repeat(501));

    assertEquals(Map.of(
        "nombre", "El nombre debe tener como máximo 100 caracteres",
        "direccion", "La dirección debe tener como máximo 200 caracteres",
        "ciudad", "La ciudad debe tener como máximo 80 caracteres",
        "provincia", "La provincia debe tener como máximo 80 caracteres",
        "telefono", "El teléfono debe tener como máximo 20 caracteres",
        "correo", "El correo debe tener como máximo 120 caracteres",
        "horario", "El horario debe tener como máximo 150 caracteres",
        "servicios", "Los servicios deben tener como máximo 500 caracteres"), f.getErrores());
  }

  @Test
  void textAtTheLimitIsAccepted() {
    AgenciaForm f = new AgenciaForm("AGE006", "n".repeat(100), "d".repeat(200), "c".repeat(80),
        "p".repeat(80), "t".repeat(20), "a@b.co", "-0.22", "-78.51", "h".repeat(150), "s".repeat(500));

    assertTrue(f.isValido(), f.getErrores().toString());
  }

  @Test
  void invalidEmailIsRejected() {
    AgenciaForm f = new AgenciaForm("AGE006", "n", "d", "c", "p", "", "correo-sin-arroba",
        "-0.22", "-78.51", "", "");

    assertEquals(Map.of("correo", "El correo electrónico no es válido"), f.getErrores());
  }

  @ParameterizedTest
  @CsvSource({
      "abc, -78.51, latitud, La latitud debe ser un número",
      "-0.22, 1e5, longitud, La longitud debe ser un número",
      "90.0000001, -78.51, latitud, La latitud debe estar entre -90 y 90",
      "-91, -78.51, latitud, La latitud debe estar entre -90 y 90",
      "-0.22, 180.5, longitud, La longitud debe estar entre -180 y 180",
      "-0.22, -181, longitud, La longitud debe estar entre -180 y 180",
      "-0.12345678, -78.51, latitud, La latitud admite como máximo 7 decimales",
      "-0.22, -78.123456789, longitud, La longitud admite como máximo 7 decimales",
      "0, 0, latitud, 'Las coordenadas no pueden ser 0, 0'",
      "-0.000, 0.0, latitud, 'Las coordenadas no pueden ser 0, 0'"})
  void coordinatesFollowTheServerRules(String latitud, String longitud, String campo, String mensaje) {
    AgenciaForm f = form("AGE006", latitud, longitud);

    assertEquals(Map.of(campo, mensaje), f.getErrores());
  }

  @ParameterizedTest
  @CsvSource({"90, 180", "-90, -180", "0, -78.5", "-0.2201640, 0", "-0.12345670, -78.1234567"})
  void coordinatesOnTheLimitsAreAccepted(String latitud, String longitud) {
    assertTrue(form("AGE006", latitud, longitud).isValido());
  }
}
