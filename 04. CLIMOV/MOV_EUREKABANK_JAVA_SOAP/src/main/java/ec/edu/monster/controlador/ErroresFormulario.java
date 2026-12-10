package ec.edu.monster.controlador;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Errores de un formulario por campo, en el orden en que se validan (mismos mensajes que la web). */
public class ErroresFormulario {

    static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private final Map<String, String> errores = new LinkedHashMap<>();

    public boolean hayErrores() {
        return !errores.isEmpty();
    }

    public String de(String campo) {
        return errores.get(campo);
    }

    public Map<String, String> todos() {
        return Collections.unmodifiableMap(errores);
    }

    /** Primer error, para mostrarlo en un aviso general. */
    public String primero() {
        return errores.isEmpty() ? null : errores.values().iterator().next();
    }

    void agregar(String campo, String mensaje) {
        errores.putIfAbsent(campo, mensaje);
    }

    /** @return true si el valor no está vacío y no supera el máximo. */
    boolean requerido(String campo, String valor, String vacio, int maximo, String largo) {
        String limpio = ValidadorDatos.limpiar(valor);
        if (limpio.isEmpty()) {
            agregar(campo, vacio);
            return false;
        }
        if (limpio.length() > maximo) {
            agregar(campo, largo);
            return false;
        }
        return true;
    }

    /** @return true si el valor opcional viene con contenido y no supera el máximo. */
    boolean opcional(String campo, String valor, int maximo, String largo) {
        String limpio = ValidadorDatos.limpiar(valor);
        if (limpio.isEmpty()) {
            return false;
        }
        if (limpio.length() > maximo) {
            agregar(campo, largo);
            return false;
        }
        return true;
    }

    void correo(String campo, String valor) {
        if (opcional(campo, valor, 120, "El correo debe tener como máximo 120 caracteres")
                && !CORREO.matcher(ValidadorDatos.limpiar(valor)).matches()) {
            agregar(campo, "El correo electrónico no es válido");
        }
    }
}
