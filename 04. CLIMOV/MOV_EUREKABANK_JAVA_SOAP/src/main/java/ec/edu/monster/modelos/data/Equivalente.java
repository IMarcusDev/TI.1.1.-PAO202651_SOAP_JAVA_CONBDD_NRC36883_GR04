package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * Importe en otra moneda con la tasa y su fecha: lo que recibe el destino de una transferencia
 * entre cuentas de distinta moneda (ECUD3 FA11, ECUD2 FA7) o el resultado de una conversión
 * (ECUD10). Desde las cuentas multimoneda el destino recibe de verdad este importe.
 */
public class Equivalente {
    private final String moneda;
    private final BigDecimal importe;
    private final BigDecimal tasa;
    private final String fechaTasa;

    public Equivalente(String moneda, BigDecimal importe, BigDecimal tasa, String fechaTasa) {
        this.moneda = moneda;
        this.importe = importe;
        this.tasa = tasa;
        this.fechaTasa = fechaTasa;
    }

    /** null si la respuesta no trae la moneda o el importe convertido (transferencia en dólares). */
    public static Equivalente de(String moneda, BigDecimal importe, BigDecimal tasa, String fechaTasa) {
        if (moneda == null || moneda.trim().isEmpty() || importe == null) {
            return null;
        }
        return new Equivalente(moneda.trim(), importe, tasa, fechaTasa == null ? "" : fechaTasa);
    }

    public String getMoneda() {
        return moneda;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public String getFechaTasa() {
        return fechaTasa;
    }
}
