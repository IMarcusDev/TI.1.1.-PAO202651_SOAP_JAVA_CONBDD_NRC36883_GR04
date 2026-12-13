package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD10: equivalente de un monto en otra moneda, calculado por el servidor (convertirMonto).
 * Informativo: no registra nada ni cambia el saldo.
 */
public class Conversion {
    private final String cuenta;
    private final BigDecimal importe;
    private final String monedaOrigen;
    private final String monedaDestino;
    private final BigDecimal tasa;
    private final BigDecimal importeConvertido;
    private final String fechaTasa;
    private final BigDecimal saldoRestante;
    private final String proveedor;

    public Conversion(String cuenta, BigDecimal importe, String monedaOrigen, String monedaDestino,
                      BigDecimal tasa, BigDecimal importeConvertido, String fechaTasa,
                      BigDecimal saldoRestante, String proveedor) {
        this.cuenta = cuenta;
        this.importe = importe;
        this.monedaOrigen = monedaOrigen;
        this.monedaDestino = monedaDestino;
        this.tasa = tasa;
        this.importeConvertido = importeConvertido;
        this.fechaTasa = fechaTasa;
        this.saldoRestante = saldoRestante;
        this.proveedor = proveedor;
    }

    public String getCuenta() {
        return cuenta;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getMonedaOrigen() {
        return monedaOrigen;
    }

    public String getMonedaDestino() {
        return monedaDestino;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public BigDecimal getImporteConvertido() {
        return importeConvertido;
    }

    public String getFechaTasa() {
        return fechaTasa;
    }

    public BigDecimal getSaldoRestante() {
        return saldoRestante;
    }

    public String getProveedor() {
        return proveedor;
    }

    public Equivalente equivalente() {
        return Equivalente.de(monedaDestino, importeConvertido, tasa, fechaTasa);
    }
}
