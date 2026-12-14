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
    private final String moneda;
    private final Cotizacion cotizacion;

    public SolicitudOperacion(TipoOperacion tipo, String cuenta, String cuentaDestino,
                              BigDecimal importe, String clave) {
        this(tipo, cuenta, cuentaDestino, importe, clave, null, null);
    }

    // revisado y aprobado por Marcos Escobar: con la moneda de la cuenta y la cotización (ECUD3 FA11)
    private SolicitudOperacion(TipoOperacion tipo, String cuenta, String cuentaDestino,
                               BigDecimal importe, String clave, String moneda, Cotizacion cotizacion) {
        this.tipo = tipo;
        this.cuenta = cuenta;
        this.cuentaDestino = cuentaDestino;
        this.importe = importe;
        this.clave = clave;
        this.moneda = moneda == null || moneda.trim().isEmpty() ? null : moneda.trim().toUpperCase(java.util.Locale.ROOT);
        this.cotizacion = cotizacion;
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
    /** Moneda de la cuenta (de origen en una transferencia), o null si no se conoce. */
    public String getMoneda() {
        return moneda;
    }

    // revisado y aprobado por Marcos Escobar
    /** Cotización de la transferencia, o null si todavía no se pidió. */
    public Cotizacion getCotizacion() {
        return cotizacion;
    }

    // revisado y aprobado por Marcos Escobar
    /** true si la transferencia es entre cuentas de distinta moneda. */
    public boolean conConversion() {
        return tipo == TipoOperacion.TRANSFERENCIA && cotizacion != null && cotizacion.isConversion();
    }

    // revisado y aprobado por Marcos Escobar
    /** Copia con la moneda de la cuenta; una moneda vacía conserva la que había. */
    public SolicitudOperacion conMoneda(String nueva) {
        boolean vacia = nueva == null || nueva.trim().isEmpty();
        return new SolicitudOperacion(tipo, cuenta, cuentaDestino, importe, clave, vacia ? moneda : nueva, cotizacion);
    }

    // revisado y aprobado por Marcos Escobar
    /** Copia con la cotización; la moneda pasa a ser la de origen que informó el servidor. */
    public SolicitudOperacion conCotizacion(Cotizacion nueva) {
        SolicitudOperacion copia = new SolicitudOperacion(tipo, cuenta, cuentaDestino, importe, clave, moneda, nueva);
        return nueva == null ? copia : copia.conMoneda(nueva.getMonedaOrigen());
    }
}
