package ec.edu.monster.integracion;

import java.math.BigDecimal;

/**
 * Tasa monedaBase -> monedaDestino publicada en fecha (yyyy-MM-dd) por el proveedor.
 * desactualizada = true cuando el proveedor falló y se usa la última tasa guardada en caché.
 */
public class TasaCambio {
    private final String monedaBase;
    private final String monedaDestino;
    private final BigDecimal tasa;
    private final String fecha;
    private final boolean desactualizada;

    public TasaCambio(String monedaBase, String monedaDestino, BigDecimal tasa, String fecha, boolean desactualizada) {
        this.monedaBase = monedaBase;
        this.monedaDestino = monedaDestino;
        this.tasa = tasa;
        this.fecha = fecha;
        this.desactualizada = desactualizada;
    }

    public TasaCambio comoDesactualizada() {
        return new TasaCambio(monedaBase, monedaDestino, tasa, fecha, true);
    }

    public String getMonedaBase() {
        return monedaBase;
    }

    public String getMonedaDestino() {
        return monedaDestino;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public String getFecha() {
        return fecha;
    }

    public boolean isDesactualizada() {
        return desactualizada;
    }
}
