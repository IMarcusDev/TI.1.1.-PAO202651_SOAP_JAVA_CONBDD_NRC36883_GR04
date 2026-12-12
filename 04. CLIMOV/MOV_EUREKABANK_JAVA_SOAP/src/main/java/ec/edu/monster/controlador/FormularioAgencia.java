package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Agencia;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;

/** Datos del formulario "Registrar agencia" y sus reglas (las mismas de AgenciaForm en la web). */
public class FormularioAgencia {

    static final String CODIGO_INVALIDO =
            "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)";
    static final String COORDENADAS_CERO = "Las coordenadas no pueden ser 0, 0";
    private static final Pattern CODIGO = Pattern.compile("AGE\\d{3}");
    private static final Pattern NUMERO = Pattern.compile("-?\\d+([.,]\\d+)?");
    private static final int MAXIMO_DECIMALES = 7;

    public String codigo;
    public String nombre;
    public String direccion;
    public String ciudad;
    public String provincia;
    public String telefono;
    public String correo;
    public String latitud;
    public String longitud;
    public String horario;
    public String servicios;

    public ErroresFormulario validar() {
        ErroresFormulario errores = new ErroresFormulario();
        String codigoLimpio = codigo();
        if (codigoLimpio.isEmpty()) {
            errores.agregar("codigo", "Ingrese el código de la agencia");
        } else if (!CODIGO.matcher(codigoLimpio).matches()) {
            errores.agregar("codigo", CODIGO_INVALIDO);
        }
        errores.requerido("nombre", nombre, "Ingrese el nombre de la agencia", 100,
                "El nombre debe tener como máximo 100 caracteres");
        errores.requerido("direccion", direccion, "Ingrese la dirección", 200,
                "La dirección debe tener como máximo 200 caracteres");
        errores.requerido("ciudad", ciudad, "Ingrese la ciudad", 80, "La ciudad debe tener como máximo 80 caracteres");
        errores.requerido("provincia", provincia, "Ingrese la provincia", 80,
                "La provincia debe tener como máximo 80 caracteres");
        errores.opcional("telefono", telefono, 20, "El teléfono debe tener como máximo 20 caracteres");
        errores.correo("correo", correo);
        BigDecimal lat = coordenada(errores, "latitud", latitud, "Ingrese la latitud", "La latitud debe ser un número",
                new BigDecimal("90"), "La latitud debe estar entre -90 y 90", "La latitud admite como máximo 7 decimales");
        BigDecimal lon = coordenada(errores, "longitud", longitud, "Ingrese la longitud",
                "La longitud debe ser un número", new BigDecimal("180"), "La longitud debe estar entre -180 y 180",
                "La longitud admite como máximo 7 decimales");
        if (lat != null && lon != null && lat.signum() == 0 && lon.signum() == 0) {
            errores.agregar("latitud", COORDENADAS_CERO);
        }
        errores.opcional("horario", horario, 150, "El horario debe tener como máximo 150 caracteres");
        errores.opcional("servicios", servicios, 500, "Los servicios deben tener como máximo 500 caracteres");
        return errores;
    }

    /** Solo después de validar sin errores. */
    public Agencia aAgencia() {
        return new Agencia(codigo(), limpio(nombre), limpio(direccion), limpio(ciudad), limpio(provincia),
                limpio(telefono), limpio(correo), limpio(horario), limpio(servicios),
                numero(latitud), numero(longitud), null);
    }

    private String codigo() {
        return limpio(codigo).toUpperCase(Locale.ROOT);
    }

    private static String limpio(String valor) {
        return ValidadorDatos.limpiar(valor);
    }

    private static BigDecimal numero(String valor) {
        return new BigDecimal(limpio(valor).replace(',', '.'));
    }

    private static BigDecimal coordenada(ErroresFormulario errores, String campo, String valor, String vacio,
                                         String noNumero, BigDecimal limite, String fueraDeRango, String decimales) {
        String texto = limpio(valor);
        if (texto.isEmpty()) {
            errores.agregar(campo, vacio);
            return null;
        }
        if (!NUMERO.matcher(texto).matches()) {
            errores.agregar(campo, noNumero);
            return null;
        }
        BigDecimal numero = numero(texto);
        if (numero.abs().compareTo(limite) > 0) {
            errores.agregar(campo, fueraDeRango);
            return null;
        }
        if (numero.stripTrailingZeros().scale() > MAXIMO_DECIMALES) {
            errores.agregar(campo, decimales);
            return null;
        }
        return numero;
    }
}
