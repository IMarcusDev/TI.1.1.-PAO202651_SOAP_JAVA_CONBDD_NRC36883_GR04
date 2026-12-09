package ec.edu.monster.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Plain unit tests of the merchant registration form (same limits as the server). */
class EstablecimientoFormTest {

  private static EstablecimientoForm valido() {
    return new EstablecimientoForm(" Farmacia Sana ", " 1790099999001 ", " Av. Colón E4-12 ",
        " 022999888 ", " info@sana.ec ", " 00100006 ");
  }

  @Test
  void validFormIsTrimmed() {
    EstablecimientoForm form = valido();

    assertTrue(form.isValido(), () -> form.getErrores().toString());
    assertEquals("Farmacia Sana", form.getNombre());
    assertEquals("1790099999001", form.getRuc());
    assertEquals("Av. Colón E4-12", form.getDireccion());
    assertEquals("022999888", form.getTelefono());
    assertEquals("info@sana.ec", form.getCorreo());
    assertEquals("00100006", form.getCuentaReceptora());
    assertEquals(Map.of("nombre", "Farmacia Sana", "ruc", "1790099999001",
        "direccion", "Av. Colón E4-12", "telefono", "022999888", "correo", "info@sana.ec",
        "cuentaReceptora", "00100006"), form.getValores());
  }

  @Test
  void phoneAndEmailAreOptional() {
    EstablecimientoForm form = new EstablecimientoForm("Tienda", "1790099999001", "Quito", null, "  ", "001");

    assertTrue(form.isValido(), () -> form.getErrores().toString());
    assertEquals("", form.getTelefono());
    assertEquals("", form.getCorreo());
  }

  @Test
  void requiredFieldsHaveTheirMessages() {
    EstablecimientoForm form = new EstablecimientoForm(null, " ", "", null, null, "  ");

    assertFalse(form.isValido());
    assertEquals(Map.of(
        "nombre", "Ingrese el nombre del establecimiento",
        "ruc", "Ingrese el RUC",
        "direccion", "Ingrese la dirección",
        "cuentaReceptora", "Ingrese la cuenta receptora"), form.getErrores());
  }

  @ParameterizedTest
  @ValueSource(strings = {"179009999900", "17900999990012", "17900999990a1"})
  void rucMustHave13Digits(String ruc) {
    EstablecimientoForm form = new EstablecimientoForm("Tienda", ruc, "Quito", "", "", "001");

    assertEquals(Map.of("ruc", "El RUC debe tener 13 dígitos"), form.getErrores());
  }

  @ParameterizedTest
  @ValueSource(strings = {"sin-arroba", "a@b", "a b@c.ec"})
  void emailMustBeValidWhenGiven(String correo) {
    EstablecimientoForm form = new EstablecimientoForm("Tienda", "1790099999001", "Quito", "", correo, "001");

    assertEquals(Map.of("correo", "El correo electrónico no es válido"), form.getErrores());
  }

  @Test
  void lengthsAreLimitedLikeTheServer() {
    EstablecimientoForm form = new EstablecimientoForm("n".repeat(121), "1790099999001",
        "d".repeat(201), "1".repeat(21), "a@b.ec", "1".repeat(31));

    assertEquals(Map.of(
        "nombre", "El nombre debe tener como máximo 120 caracteres",
        "direccion", "La dirección debe tener como máximo 200 caracteres",
        "telefono", "El teléfono debe tener como máximo 20 caracteres",
        "cuentaReceptora", "La cuenta debe tener como máximo 30 caracteres"), form.getErrores());
    assertTrue(new EstablecimientoForm("n".repeat(120), "1790099999001", "d".repeat(200),
        "1".repeat(20), "", "1".repeat(30)).isValido());
  }
}
