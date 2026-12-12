package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
/**
 * Equivalente de un importe en otra moneda (RQF-010 y RQF-003.1). En una transferencia
 * con conversión se guarda en CONVERSIONES enlazado al movimiento.
 */
public class Conversion {
  private int idMovimiento;
  private final String monedaOrigen;
  private final String monedaDestino;
  private final BigDecimal tasa;
  private final BigDecimal importeOrigen;
  private final BigDecimal importeConvertido;
  private final LocalDate fechaTasa;
  private final String proveedor;

  public Conversion(
    String monedaOrigen,
    String monedaDestino,
    BigDecimal tasa,
    BigDecimal importeOrigen,
    BigDecimal importeConvertido,
    LocalDate fechaTasa,
    String proveedor
  ) {
    this.monedaOrigen = monedaOrigen;
    this.monedaDestino = monedaDestino;
    this.tasa = tasa;
    this.importeOrigen = importeOrigen;
    this.importeConvertido = importeConvertido;
    this.fechaTasa = fechaTasa;
    this.proveedor = proveedor;
  }

  public int getIdMovimiento() {
    return idMovimiento;
  }

  public void setIdMovimiento(int idMovimiento) {
    this.idMovimiento = idMovimiento;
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

  public BigDecimal getImporteOrigen() {
    return importeOrigen;
  }

  public BigDecimal getImporteConvertido() {
    return importeConvertido;
  }

  public LocalDate getFechaTasa() {
    return fechaTasa;
  }

  public String getProveedor() {
    return proveedor;
  }
}
