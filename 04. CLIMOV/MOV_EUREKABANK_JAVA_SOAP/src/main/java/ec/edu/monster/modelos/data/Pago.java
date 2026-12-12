package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

/** Pago QR (RF18-RF21). El estado y la anulación los decide el servidor; el móvil solo los muestra. */
public class Pago {
    public static final String ESTADO_PAGADO = "PAGADO";
    public static final String ESTADO_ANULADO = "ANULADO";

    private final String referencia;
    private final String fecha;
    private final String comercio;
    private final String ruc;
    private final String cuentaOrigen;
    private final BigDecimal importe;
    private final String moneda;
    private final String estado;
    private final String numeroMovimiento;
    private final BigDecimal nuevoSaldo;
    private final String anuladoPor;
    private final String motivoAnulacion;
    private final String fechaAnulacion;

    public Pago(String referencia, String fecha, String comercio, String ruc, String cuentaOrigen,
                BigDecimal importe, String moneda, String estado, String numeroMovimiento,
                BigDecimal nuevoSaldo, String anuladoPor, String motivoAnulacion, String fechaAnulacion) {
        this.referencia = referencia;
        this.fecha = fecha;
        this.comercio = comercio;
        this.ruc = ruc;
        this.cuentaOrigen = cuentaOrigen;
        this.importe = importe;
        this.moneda = moneda;
        this.estado = estado;
        this.numeroMovimiento = numeroMovimiento;
        this.nuevoSaldo = nuevoSaldo;
        this.anuladoPor = anuladoPor;
        this.motivoAnulacion = motivoAnulacion;
        this.fechaAnulacion = fechaAnulacion;
    }

    public boolean estaAnulado() {
        return ESTADO_ANULADO.equals(estado);
    }

    public String getReferencia() {
        return referencia;
    }

    public String getFecha() {
        return fecha;
    }

    public String getComercio() {
        return comercio;
    }

    public String getRuc() {
        return ruc;
    }

    public String getCuentaOrigen() {
        return cuentaOrigen;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getMoneda() {
        return moneda;
    }

    public String getEstado() {
        return estado;
    }

    public String getNumeroMovimiento() {
        return numeroMovimiento;
    }

    public BigDecimal getNuevoSaldo() {
        return nuevoSaldo;
    }

    public String getAnuladoPor() {
        return anuladoPor;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public String getFechaAnulacion() {
        return fechaAnulacion;
    }
}
