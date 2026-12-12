package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

/** RF09: saldo en USD de una cuenta y su equivalente en otra moneda. Informativo: no se guarda. */
public class Conversion {
    private final Cuenta cuenta;
    private final String monedaDestino;
    private final BigDecimal tasa;
    private final BigDecimal resultado;
    private final String fechaTasa;
    private final boolean desactualizada;

    public Conversion(Cuenta cuenta, String monedaDestino, BigDecimal tasa, BigDecimal resultado,
                      String fechaTasa, boolean desactualizada) {
        this.cuenta = cuenta;
        this.monedaDestino = monedaDestino;
        this.tasa = tasa;
        this.resultado = resultado;
        this.fechaTasa = fechaTasa;
        this.desactualizada = desactualizada;
    }

    public Cuenta getCuenta() {
        return cuenta;
    }

    public String getMonedaDestino() {
        return monedaDestino;
    }

    public BigDecimal getTasa() {
        return tasa;
    }

    public BigDecimal getResultado() {
        return resultado;
    }

    public String getFechaTasa() {
        return fechaTasa;
    }

    public boolean isDesactualizada() {
        return desactualizada;
    }
}
