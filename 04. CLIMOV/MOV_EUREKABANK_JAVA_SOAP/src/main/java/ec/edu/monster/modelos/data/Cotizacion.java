package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD3 FA11: cotización de una transferencia (cotizarTransferencia) antes de confirmarla. Con
 * cuentas de la misma moneda no hay conversión y el destino recibe el mismo importe; con monedas
 * distintas trae la tasa, su fecha y lo que recibirá el destino. No registra nada.
 */
public class Cotizacion {
    private final boolean conversion;
    private final BigDecimal importe;
    private final String monedaOrigen;
    private final String monedaDestino;
    private final BigDecimal importeConvertido;
    private final BigDecimal tasa;
    private final String fechaTasa;

    public Cotizacion(boolean conversion, BigDecimal importe, String monedaOrigen, String monedaDestino,
                      BigDecimal importeConvertido, BigDecimal tasa, String fechaTasa) {
        this.conversion = conversion;
        this.importe = importe;
        this.monedaOrigen = monedaOrigen;
        this.monedaDestino = monedaDestino;
        this.importeConvertido = importeConvertido;
        this.tasa = tasa;
        this.fechaTasa = fechaTasa == null ? "" : fechaTasa;
    }

    /** true si las cuentas tienen monedas distintas y el servidor convertirá el importe. */
    public boolean isConversion() {
        return conversion && importeConvertido != null;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    /** Moneda de la cuenta de origen: en ella se debita el importe. */
    public String getMonedaOrigen() {
        return monedaOrigen;
    }

    public String getMonedaDestino() {
        return monedaDestino;
    }

    public BigDecimal getImporteConvertido() {
        return importeConvertido;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public String getFechaTasa() {
        return fechaTasa;
    }

    /** Lo que recibirá el destino con la tasa y su fecha, o null si no hay conversión. */
    public Equivalente acreditado() {
        return isConversion() ? Equivalente.de(monedaDestino, importeConvertido, tasa, fechaTasa) : null;
    }
}
