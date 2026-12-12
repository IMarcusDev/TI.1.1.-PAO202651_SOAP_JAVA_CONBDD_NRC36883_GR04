package ec.edu.monster.modelos.data;

import java.util.regex.Pattern;

/**
 * Contenido de un QR de pago: EUREKABANK|PAY|&lt;uuid&gt; (misma regla que el servidor y la web). No lleva
 * cuentas, saldos ni datos personales, y no autoriza un pago por sí mismo: el servidor lo valida.
 */
public final class CodigoQr {

    public static final String FORMATO_INVALIDO = "El código QR no tiene un formato válido";
    private static final Pattern CONTENIDO = Pattern.compile(
            "EUREKABANK\\|PAY\\|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private CodigoQr() { }

    public static boolean esValido(String contenido) {
        return contenido != null && CONTENIDO.matcher(contenido.trim()).matches();
    }
}
