package ec.edu.monster.controladores;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validation of the merchant registration form (plain Java, no servlet API), with the same
 * limits as the server so the user sees every problem at once. The server validates again.
 * Errors and typed values are kept per field name so the view can show them under each input.
 */
public final class EstablecimientoForm {
  private static final Pattern RUC = Pattern.compile("\\d{13}");
  private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

  private final Map<String, String> errores = new LinkedHashMap<>();
  private final Map<String, String> valores = new LinkedHashMap<>();

  public EstablecimientoForm(String nombre, String ruc, String direccion, String telefono,
      String correo, String cuentaReceptora) {
    requerido("nombre", nombre, "Ingrese el nombre del establecimiento",
        120, "El nombre debe tener como máximo 120 caracteres");
    if (requerido("ruc", ruc, "Ingrese el RUC", 13, "El RUC debe tener 13 dígitos")
        && !RUC.matcher(valores.get("ruc")).matches()) {
      errores.put("ruc", "El RUC debe tener 13 dígitos");
    }
    requerido("direccion", direccion, "Ingrese la dirección",
        200, "La dirección debe tener como máximo 200 caracteres");
    opcional("telefono", telefono, 20, "El teléfono debe tener como máximo 20 caracteres");
    if (opcional("correo", correo, 120, "El correo debe tener como máximo 120 caracteres")
        && !valores.get("correo").isEmpty() && !CORREO.matcher(valores.get("correo")).matches()) {
      errores.put("correo", "El correo electrónico no es válido");
    }
    requerido("cuentaReceptora", cuentaReceptora, "Ingrese la cuenta receptora",
        MovimientoForm.MAX_CUENTA, "La cuenta debe tener como máximo 30 caracteres");
  }

  public boolean isValido() {
    return errores.isEmpty();
  }

  public Map<String, String> getErrores() {
    return Collections.unmodifiableMap(errores);
  }

  /** Trimmed values, kept in the form when it is shown again. */
  public Map<String, String> getValores() {
    return Collections.unmodifiableMap(valores);
  }

  public String getNombre() {
    return valores.get("nombre");
  }

  public String getRuc() {
    return valores.get("ruc");
  }

  public String getDireccion() {
    return valores.get("direccion");
  }

  public String getTelefono() {
    return valores.get("telefono");
  }

  public String getCorreo() {
    return valores.get("correo");
  }

  public String getCuentaReceptora() {
    return valores.get("cuentaReceptora");
  }

  // Stores the trimmed value; returns true when it is present and within the limit
  private boolean requerido(String campo, String valor, String vacio, int maximo, String largo) {
    String limpio = limpiar(campo, valor);
    if (limpio.isEmpty()) {
      errores.put(campo, vacio);
      return false;
    }
    return dentroDelLimite(campo, limpio, maximo, largo);
  }

  private boolean opcional(String campo, String valor, int maximo, String largo) {
    return dentroDelLimite(campo, limpiar(campo, valor), maximo, largo);
  }

  private String limpiar(String campo, String valor) {
    String limpio = valor == null ? "" : valor.strip();
    valores.put(campo, limpio);
    return limpio;
  }

  private boolean dentroDelLimite(String campo, String limpio, int maximo, String largo) {
    if (limpio.length() > maximo) {
      errores.put(campo, largo);
      return false;
    }
    return true;
  }
}
