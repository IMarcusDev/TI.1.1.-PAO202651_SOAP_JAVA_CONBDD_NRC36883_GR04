package ec.edu.monster.controladores;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validation of the agency registration form (plain Java, no servlet API), with the same
 * rules and messages as the server so the user sees every problem at once. The server
 * validates again. Errors and typed values are kept per field name so the view can show them
 * under each input; the coordinates accept a comma as decimal separator.
 */
public final class AgenciaForm {
  static final String CODIGO_INVALIDO =
      "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)";
  static final String COORDENADAS_CERO = "Las coordenadas no pueden ser 0, 0";

  private static final Pattern CODIGO = Pattern.compile("AGE\\d{3}");
  private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
  // Plain decimal number: no exponent, no thousands separator
  private static final Pattern NUMERO = Pattern.compile("-?\\d+([.,]\\d+)?");
  // The columns are DECIMAL(10,7)
  private static final int MAXIMO_DECIMALES = 7;

  private final Map<String, String> errores = new LinkedHashMap<>();
  private final Map<String, String> valores = new LinkedHashMap<>();
  private BigDecimal latitud;
  private BigDecimal longitud;

  public AgenciaForm(String codigo, String nombre, String direccion, String ciudad, String provincia,
      String telefono, String correo, String latitud, String longitud, String horario, String servicios) {
    String limpio = limpiar("codigo", codigo);
    if (limpio.isEmpty()) {
      errores.put("codigo", "Ingrese el código de la agencia");
    } else if (!CODIGO.matcher(limpio.toUpperCase(Locale.ROOT)).matches()) {
      errores.put("codigo", CODIGO_INVALIDO);
    }
    requerido("nombre", nombre, "Ingrese el nombre de la agencia",
        100, "El nombre debe tener como máximo 100 caracteres");
    requerido("direccion", direccion, "Ingrese la dirección",
        200, "La dirección debe tener como máximo 200 caracteres");
    requerido("ciudad", ciudad, "Ingrese la ciudad", 80, "La ciudad debe tener como máximo 80 caracteres");
    requerido("provincia", provincia, "Ingrese la provincia",
        80, "La provincia debe tener como máximo 80 caracteres");
    opcional("telefono", telefono, 20, "El teléfono debe tener como máximo 20 caracteres");
    if (opcional("correo", correo, 120, "El correo debe tener como máximo 120 caracteres")
        && !valores.get("correo").isEmpty() && !CORREO.matcher(valores.get("correo")).matches()) {
      errores.put("correo", "El correo electrónico no es válido");
    }
    this.latitud = coordenada("latitud", latitud, "Ingrese la latitud", "La latitud debe ser un número",
        new BigDecimal("90"), "La latitud debe estar entre -90 y 90",
        "La latitud admite como máximo 7 decimales");
    this.longitud = coordenada("longitud", longitud, "Ingrese la longitud", "La longitud debe ser un número",
        new BigDecimal("180"), "La longitud debe estar entre -180 y 180",
        "La longitud admite como máximo 7 decimales");
    // 0, 0 is the typical value of coordinates never loaded
    if (this.latitud != null && this.longitud != null
        && this.latitud.signum() == 0 && this.longitud.signum() == 0) {
      errores.put("latitud", COORDENADAS_CERO);
    }
    opcional("horario", horario, 150, "El horario debe tener como máximo 150 caracteres");
    opcional("servicios", servicios, 500, "Los servicios deben tener como máximo 500 caracteres");
  }

  public boolean isValido() {
    return errores.isEmpty();
  }

  public Map<String, String> getErrores() {
    return Collections.unmodifiableMap(errores);
  }

  /** Trimmed values as typed, kept in the form when it is shown again. */
  public Map<String, String> getValores() {
    return Collections.unmodifiableMap(valores);
  }

  /** Code in upper case, e.g. AGE006. */
  public String getCodigo() {
    return valores.get("codigo").toUpperCase(Locale.ROOT);
  }

  public String getNombre() {
    return valores.get("nombre");
  }

  public String getDireccion() {
    return valores.get("direccion");
  }

  public String getCiudad() {
    return valores.get("ciudad");
  }

  public String getProvincia() {
    return valores.get("provincia");
  }

  public String getTelefono() {
    return valores.get("telefono");
  }

  public String getCorreo() {
    return valores.get("correo");
  }

  /** Parsed latitude, or null when it is missing or not a number. */
  public BigDecimal getLatitud() {
    return latitud;
  }

  /** Parsed longitude, or null when it is missing or not a number. */
  public BigDecimal getLongitud() {
    return longitud;
  }

  public String getHorario() {
    return valores.get("horario");
  }

  public String getServicios() {
    return valores.get("servicios");
  }

  // Parses a coordinate and checks its range and decimals; null when it is not a number
  private BigDecimal coordenada(String campo, String valor, String vacio, String noNumero,
      BigDecimal maximo, String fueraDeRango, String decimales) {
    String limpio = limpiar(campo, valor);
    if (limpio.isEmpty()) {
      errores.put(campo, vacio);
      return null;
    }
    if (!NUMERO.matcher(limpio).matches()) {
      errores.put(campo, noNumero);
      return null;
    }
    BigDecimal numero = new BigDecimal(limpio.replace(',', '.'));
    if (numero.abs().compareTo(maximo) > 0) {
      errores.put(campo, fueraDeRango);
    } else if (numero.stripTrailingZeros().scale() > MAXIMO_DECIMALES) {
      errores.put(campo, decimales);
    }
    return numero;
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
