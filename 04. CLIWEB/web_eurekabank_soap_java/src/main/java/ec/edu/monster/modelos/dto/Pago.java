package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * One QR payment (receipt or history row), dates already formatted (dd/MM/yyyy HH:mm) and
 * the movement number with six digits. nuevoSaldo only comes after paying or reversing.
 * Read by the views through EL, which (Jakarta EE 10) does not resolve record accessors:
 * every property the views use has a JavaBean getter.
 */
public record Pago(
    String referencia,
    String fecha,
    String comercio,
    String ruc,
    String cuentaOrigen,
    BigDecimal importe,
    String moneda,
    String estado,
    String numeroMovimiento,
    BigDecimal nuevoSaldo,
    String anuladoPor,
    String motivoAnulacion,
    String fechaAnulacion) {

  // Payment states sent by the server
  public static final String PAGADO = "PAGADO";
  public static final String ANULADO = "ANULADO";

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

  public String getImporteFormateado() {
    return Formatos.dinero(importe);
  }

  public String getMoneda() {
    return moneda;
  }

  public String getEstado() {
    return estado;
  }

  /** Only a PAGADO payment can be reversed by an employee. */
  public boolean isPagado() {
    return PAGADO.equals(estado);
  }

  public boolean isAnulado() {
    return ANULADO.equals(estado);
  }

  public String getNumeroMovimiento() {
    return numeroMovimiento;
  }

  public BigDecimal getNuevoSaldo() {
    return nuevoSaldo;
  }

  public String getNuevoSaldoFormateado() {
    return Formatos.dinero(nuevoSaldo);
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
