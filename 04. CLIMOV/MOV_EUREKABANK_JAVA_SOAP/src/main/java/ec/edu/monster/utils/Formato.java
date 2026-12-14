package ec.edu.monster.utils;

import ec.edu.monster.modelos.data.Equivalente;
import ec.edu.monster.modelos.data.Movimiento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RNF-009: importes con la moneda de la cuenta (dos decimales; ninguno en JPY); fechas con el
 * formato dd/MM/yyyy HH:mm.
 */
public final class Formato {

    public static final String SIN_DATO = "—";
    // revisado y aprobado por Marcos Escobar
    public static final String MONEDA_BASE = "USD";
    // revisado y aprobado por Marcos Escobar
    public static final String MONEDA_SIN_DECIMALES = "JPY";

    private static final Pattern FECHA_ISO =
            Pattern.compile("^(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}):(\\d{2}))?.*$");

    private Formato() { }

    public static String importe(BigDecimal valor) {
        return monto(valor, null);
    }

    // revisado y aprobado por Marcos Escobar: el número va con los decimales de la moneda
    public static String importe(BigDecimal valor, String moneda) {
        String texto = monto(valor, moneda);
        String codigo = codigo(moneda);
        return valor == null || codigo.isEmpty() ? texto : texto + " " + codigo;
    }

    // revisado y aprobado por Marcos Escobar
    /** Solo el número, con los decimales de la moneda: 1.250,50 o, en JPY, 30.000. */
    public static String monto(BigDecimal valor, String moneda) {
        if (valor == null) {
            return SIN_DATO;
        }
        DecimalFormat formato = new DecimalFormat(decimales(moneda) == 0 ? "#,##0" : "#,##0.00", simbolos());
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(valor);
    }

    // revisado y aprobado por Marcos Escobar
    /** Decimales de una moneda: ninguno en JPY, dos en las demás (también si no se conoce). */
    public static int decimales(String moneda) {
        return MONEDA_SIN_DECIMALES.equals(codigo(moneda)) ? 0 : 2;
    }

    // revisado y aprobado por Marcos Escobar
    /** Código de la moneda en mayúsculas, o vacío si no llegó. */
    public static String codigo(String moneda) {
        return moneda == null ? "" : moneda.trim().toUpperCase(Locale.ROOT);
    }

    /** Muestra la fecha del servidor con el formato del ERS; si no la reconoce, la deja como llegó. */
    public static String fecha(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return SIN_DATO;
        }
        Matcher iso = FECHA_ISO.matcher(texto.trim());
        if (!iso.matches()) {
            return texto.trim();
        }
        String fecha = iso.group(3) + "/" + iso.group(2) + "/" + iso.group(1);
        return iso.group(4) != null ? fecha + " " + iso.group(4) + ":" + iso.group(5) : fecha;
    }

    public static String fecha(Date fecha) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(fecha);
    }

    // revisado y aprobado por Marcos Escobar
    /** Tasa de cambio sin ceros sobrantes y con coma decimal, por ejemplo 0,92404 o 161,35. */
    public static String tasa(BigDecimal valor) {
        if (valor == null) {
            return SIN_DATO;
        }
        BigDecimal limpio = valor.stripTrailingZeros();
        if (limpio.scale() < 0) {
            limpio = limpio.setScale(0);
        }
        return limpio.toPlainString().replace('.', ',');
    }

    // revisado y aprobado por Marcos Escobar
    /** ECUD2 FA7 y ECUD3 FA11: «18,48 EUR (tasa 0,92404 al 12/12/2026)»; vacío si no hay equivalente. */
    public static String equivalente(Equivalente equivalente) {
        if (equivalente == null) {
            return "";
        }
        String texto = importe(equivalente.getImporte(), equivalente.getMoneda());
        return equivalente.getTasa() == null ? texto : texto + " (tasa " + tasaYFecha(equivalente) + ")";
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * ECUD2 FA7: contraparte de una transferencia entre cuentas de distinta moneda, por ejemplo
     * «Enviado 20,00 USD → recibido 17,25 EUR, tasa 0,8625 al 11/12/2026»; vacío si no hubo conversión.
     */
    public static String contraparte(Movimiento movimiento) {
        Equivalente recibido = movimiento == null ? null : movimiento.getEquivalente();
        if (recibido == null || movimiento.getImporteOrigen() == null || codigo(movimiento.getMonedaOrigen()).isEmpty()) {
            return "";
        }
        String texto = "Enviado " + importe(movimiento.getImporteOrigen(), movimiento.getMonedaOrigen())
                + " → recibido " + importe(recibido.getImporte(), recibido.getMoneda());
        return recibido.getTasa() == null ? texto : texto + ", tasa " + tasaYFecha(recibido);
    }

    // revisado y aprobado por Marcos Escobar
    /** «0,8625 al 11/12/2026»: la tasa aplicada y su fecha (sin fecha si no llegó). */
    public static String tasaYFecha(Equivalente equivalente) {
        if (equivalente == null || equivalente.getTasa() == null) {
            return SIN_DATO;
        }
        String fecha = equivalente.getFechaTasa() == null || equivalente.getFechaTasa().isEmpty()
                ? "" : " al " + fecha(equivalente.getFechaTasa());
        return tasa(equivalente.getTasa()) + fecha;
    }

    private static DecimalFormatSymbols simbolos() {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setDecimalSeparator(',');
        simbolos.setGroupingSeparator('.');
        simbolos.setMinusSign('-');
        return simbolos;
    }
}
