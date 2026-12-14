package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Datos de la cuenta que devuelve consultarMovimientos.
 *
 * @author Marcos Escobar
 */
//revisado y aprovado por Marcos Escobar
public class CuentaDTO {
  private String numeroCuenta;
  private String titular;
  private String moneda;
  private BigDecimal saldo;
  private String estadoCuenta;

  public CuentaDTO() {
  }

  // revisado y aprobado por Marcos Escobar: la moneda es la de la cuenta (CUENTAS.MONEDA_CUENTA).
  public CuentaDTO(String numeroCuenta, String titular, double saldo, String estadoCuenta, String moneda) {
    this.numeroCuenta = numeroCuenta;
    this.titular = titular;
    this.moneda = moneda;
    this.saldo = MovimientoDTO.monto(saldo);
    this.estadoCuenta = estadoCuenta;
  }

  public String getNumeroCuenta() {
    return numeroCuenta;
  }

  public void setNumeroCuenta(String numeroCuenta) {
    this.numeroCuenta = numeroCuenta;
  }

  public String getTitular() {
    return titular;
  }

  public void setTitular(String titular) {
    this.titular = titular;
  }

  public String getMoneda() {
    return moneda;
  }

  public void setMoneda(String moneda) {
    this.moneda = moneda;
  }

  public BigDecimal getSaldo() {
    return saldo;
  }

  public void setSaldo(BigDecimal saldo) {
    this.saldo = saldo;
  }

  public String getEstadoCuenta() {
    return estadoCuenta;
  }

  public void setEstadoCuenta(String estadoCuenta) {
    this.estadoCuenta = estadoCuenta;
  }
}
