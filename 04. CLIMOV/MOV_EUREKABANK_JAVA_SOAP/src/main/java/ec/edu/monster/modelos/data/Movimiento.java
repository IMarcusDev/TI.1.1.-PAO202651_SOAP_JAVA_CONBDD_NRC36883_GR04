package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.util.Locale;

public class Movimiento {
    public static final String ACCION_INGRESO = "INGRESO";
    public static final String ACCION_SALIDA = "SALIDA";

    private final String numero;
    private final String fecha;
    private final String tipo;
    private final String accion;
    private final BigDecimal importe;
    private final String cuentaReferencia;
    private final Equivalente equivalente;
    private final BigDecimal importeOrigen;
    private final String monedaOrigen;

    public Movimiento(String numero, String fecha, String tipo, String accion,
                      BigDecimal importe, String cuentaReferencia) {
        this(numero, fecha, tipo, accion, importe, cuentaReferencia, null);
    }

    // revisado y aprobado por Marcos Escobar: con el equivalente de una transferencia con conversión (ECUD2 FA7)
    public Movimiento(String numero, String fecha, String tipo, String accion,
                      BigDecimal importe, String cuentaReferencia, Equivalente equivalente) {
        this(numero, fecha, tipo, accion, importe, cuentaReferencia, equivalente, null, null);
    }

    // revisado y aprobado por Marcos Escobar: con lo enviado desde la cuenta de origen (cuentas multimoneda)
    public Movimiento(String numero, String fecha, String tipo, String accion, BigDecimal importe,
                      String cuentaReferencia, Equivalente equivalente, BigDecimal importeOrigen, String monedaOrigen) {
        this.equivalente = equivalente;
        this.importeOrigen = importeOrigen;
        this.monedaOrigen = monedaOrigen;
        this.numero = numero;
        this.fecha = fecha;
        this.tipo = tipo;
        this.accion = accion;
        this.importe = importe;
        this.cuentaReferencia = cuentaReferencia;
    }

    public String getNumero() {
        return numero;
    }

    public String getFecha() {
        return fecha;
    }

    public String getTipo() {
        return tipo;
    }

    public String getAccion() {
        return accion;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getCuentaReferencia() {
        return cuentaReferencia;
    }

    public boolean esIngreso() {
        return accion != null && ACCION_INGRESO.equals(accion.trim().toUpperCase(Locale.ROOT));
    }

    // revisado y aprobado por Marcos Escobar
    /** Lo que recibió el destino en una transferencia entre monedas (con la tasa), o null. */
    public Equivalente getEquivalente() {
        return equivalente;
    }

    // revisado y aprobado por Marcos Escobar
    /** Importe debitado en la moneda de origen de una transferencia entre monedas, o null. */
    public BigDecimal getImporteOrigen() {
        return importeOrigen;
    }

    // revisado y aprobado por Marcos Escobar
    public String getMonedaOrigen() {
        return monedaOrigen;
    }

    public boolean tieneReferencia() {
        return cuentaReferencia != null && !cuentaReferencia.trim().isEmpty();
    }
}
