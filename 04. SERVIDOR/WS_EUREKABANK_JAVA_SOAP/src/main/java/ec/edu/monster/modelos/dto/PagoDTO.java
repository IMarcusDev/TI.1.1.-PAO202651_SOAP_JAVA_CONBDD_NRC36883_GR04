package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Pago;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Comprobante electrónico de un pago con QR (RF19). No incluye la cuenta receptora.
 * nuevoSaldo es el saldo de la cuenta del cliente después de pagar o anular; solo
 * viene en pagarQr y anularPago (en consultas y en el historial es null).
 */
public class PagoDTO {
  // Mismo formato de fecha que MovimientoDTO.
  private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  private String referencia;
  private String fecha;
  private String comercio;
  private String ruc;
  private String cuentaOrigen;
  private BigDecimal importe;
  private String moneda;
  private String estadoPago;
  private int numeroMovimiento;
  private BigDecimal nuevoSaldo;
  private String anuladoPor;
  private String motivoAnulacion;
  private String fechaAnulacion;

  public PagoDTO() {
  }

  public static PagoDTO desde(Pago p) {
    PagoDTO dto = new PagoDTO();
    dto.referencia = p.referencia();
    dto.fecha = fecha(p.fechaPago());
    dto.comercio = p.comercio();
    dto.ruc = p.ruc();
    dto.cuentaOrigen = p.cuentaOrigen();
    dto.importe = p.importe() == null ? null : p.importe().setScale(2, RoundingMode.HALF_UP);
    dto.moneda = p.moneda();
    dto.estadoPago = p.estado();
    dto.numeroMovimiento = p.idMovimiento();
    dto.anuladoPor = p.anuladoPor();
    dto.motivoAnulacion = p.motivoAnulacion();
    dto.fechaAnulacion = p.fechaAnulacion() == null ? null : fecha(p.fechaAnulacion());
    return dto;
  }

  public static String fecha(LocalDateTime fecha) {
    return fecha == null ? "" : fecha.format(FORMATO_FECHA);
  }

  public String getReferencia() {
    return referencia;
  }

  public void setReferencia(String referencia) {
    this.referencia = referencia;
  }

  public String getFecha() {
    return fecha;
  }

  public void setFecha(String fecha) {
    this.fecha = fecha;
  }

  public String getComercio() {
    return comercio;
  }

  public void setComercio(String comercio) {
    this.comercio = comercio;
  }

  public String getRuc() {
    return ruc;
  }

  public void setRuc(String ruc) {
    this.ruc = ruc;
  }

  public String getCuentaOrigen() {
    return cuentaOrigen;
  }

  public void setCuentaOrigen(String cuentaOrigen) {
    this.cuentaOrigen = cuentaOrigen;
  }

  public BigDecimal getImporte() {
    return importe;
  }

  public void setImporte(BigDecimal importe) {
    this.importe = importe;
  }

  public String getMoneda() {
    return moneda;
  }

  public void setMoneda(String moneda) {
    this.moneda = moneda;
  }

  public String getEstadoPago() {
    return estadoPago;
  }

  public void setEstadoPago(String estadoPago) {
    this.estadoPago = estadoPago;
  }

  public int getNumeroMovimiento() {
    return numeroMovimiento;
  }

  public void setNumeroMovimiento(int numeroMovimiento) {
    this.numeroMovimiento = numeroMovimiento;
  }

  public BigDecimal getNuevoSaldo() {
    return nuevoSaldo;
  }

  public void setNuevoSaldo(BigDecimal nuevoSaldo) {
    this.nuevoSaldo = nuevoSaldo;
  }

  public String getAnuladoPor() {
    return anuladoPor;
  }

  public void setAnuladoPor(String anuladoPor) {
    this.anuladoPor = anuladoPor;
  }

  public String getMotivoAnulacion() {
    return motivoAnulacion;
  }

  public void setMotivoAnulacion(String motivoAnulacion) {
    this.motivoAnulacion = motivoAnulacion;
  }

  public String getFechaAnulacion() {
    return fechaAnulacion;
  }

  public void setFechaAnulacion(String fechaAnulacion) {
    this.fechaAnulacion = fechaAnulacion;
  }
}
