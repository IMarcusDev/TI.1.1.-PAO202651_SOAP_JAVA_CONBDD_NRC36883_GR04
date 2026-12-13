package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.TipoOperacion;
import java.math.BigDecimal;

/** Datos ya validados de un depósito, retiro o transferencia, listos para enviar al servidor. */
public class SolicitudOperacion {
    private final TipoOperacion tipo;
    private final String cuenta;
    private final String cuentaDestino;
    private final BigDecimal importe;
    private final String clave;
    private final String monedaDestino;

    public SolicitudOperacion(TipoOperacion tipo, String cuenta, String cuentaDestino,
                              BigDecimal importe, String clave) {
        this(tipo, cuenta, cuentaDestino, importe, clave, null);
    }

    // revisado y aprobado por Marcos Escobar: moneda de recepción opcional de la transferencia (ECUD3 FA11)
    public SolicitudOperacion(TipoOperacion tipo, String cuenta, String cuentaDestino,
                              BigDecimal importe, String clave, String monedaDestino) {
        this.tipo = tipo;
        this.cuenta = cuenta;
        this.cuentaDestino = cuentaDestino;
        this.importe = importe;
        this.clave = clave;
        this.monedaDestino = monedaDestino == null || monedaDestino.trim().isEmpty() ? null : monedaDestino.trim();
    }

    public TipoOperacion getTipo() {
        return tipo;
    }

    /** Cuenta del depósito o del retiro, o cuenta de origen de la transferencia. */
    public String getCuenta() {
        return cuenta;
    }

    public String getCuentaDestino() {
        return cuentaDestino;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    /** Clave de la cuenta; vacía cuando opera el propio cliente o en un depósito. */
    public String getClave() {
        return clave;
    }

    // revisado y aprobado por Marcos Escobar
    /** Moneda en la que el destino ve el equivalente, o null si es una transferencia en dólares. */
    public String getMonedaDestino() {
        return monedaDestino;
    }

    // revisado y aprobado por Marcos Escobar
    public boolean conConversion() {
        return tipo == TipoOperacion.TRANSFERENCIA && monedaDestino != null;
    }
}
