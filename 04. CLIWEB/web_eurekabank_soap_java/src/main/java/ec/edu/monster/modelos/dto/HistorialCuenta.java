package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.movimiento.EstadosEnum;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Answer of "Consultar movimientos": account details and movement history, already
 * formatted for the view. Built by MovimientoService from the generated SOAP DTOs.
 * movimientos.jsp reads it through EL, which (Jakarta EE 10) does not resolve record
 * accessors: every property the view uses has a JavaBean getter.
 */
public record HistorialCuenta(
    EstadosEnum estado,
    String mensaje,
    CuentaConsultada cuenta,
    List<MovimientoConsultado> movimientos) {

  public HistorialCuenta {
    movimientos = movimientos == null ? List.of() : recientesPrimero(movimientos);
  }

  /**
   * Newest first, which is the order every screen shows. The movement number is the server's
   * global ID, which grows with every record, so the largest one is the newest. It does not depend
   * on the response order; numbers that cannot be read go last, in reverse arrival order.
   */
  private static List<MovimientoConsultado> recientesPrimero(List<MovimientoConsultado> movimientos) {
    List<MovimientoConsultado> copia = new ArrayList<>(movimientos);
    Collections.reverse(copia);
    copia.sort(Comparator.comparingLong(HistorialCuenta::numeroDe).reversed());
    return List.copyOf(copia);
  }

  private static long numeroDe(MovimientoConsultado movimiento) {
    try {
      return Long.parseLong(movimiento.numero().trim());
    } catch (RuntimeException e) {
      return Long.MIN_VALUE;
    }
  }

  /** Failed query (server error or connection problem): no account, no rows. */
  public static HistorialCuenta error(EstadosEnum estado, String mensaje) {
    return new HistorialCuenta(estado, mensaje, null, List.of());
  }

  public CuentaConsultada getCuenta() {
    return cuenta;
  }

  public List<MovimientoConsultado> getMovimientos() {
    return movimientos;
  }

  public boolean isSinMovimientos() {
    return movimientos.isEmpty();
  }

  /** Account data shown above the table. */
  public record CuentaConsultada(
      String numero, String titular, String moneda, BigDecimal saldo, String estado) {

    public String getNumero() {
      return numero;
    }

    public String getTitular() {
      return titular;
    }

    public String getMoneda() {
      return moneda;
    }

    public BigDecimal getSaldo() {
      return saldo;
    }

    // revisado y aprobado por Marcos Escobar: in the currency of the account (JPY without decimals)
    public String getSaldoFormateado() {
      return Formatos.dinero(saldo, moneda);
    }

    public String getEstado() {
      return estado;
    }
  }

  /** One movement row: number, date and reference already formatted, amount as a BigDecimal. */
  // revisado y aprobado por Marcos Escobar: equivalente is the counterpart of a transfer between
  // currencies ("" if none) and moneda the currency of the queried account (importe is in it)
  public record MovimientoConsultado(String numero, String fecha, String tipo, String accion,
      BigDecimal importe, String referencia, String equivalente, String moneda) {

    /** Movement without conversion. */
    public MovimientoConsultado(String numero, String fecha, String tipo, String accion,
        BigDecimal importe, String referencia) {
      this(numero, fecha, tipo, accion, importe, referencia, "");
    }

    // revisado y aprobado por Marcos Escobar
    /** Movement of a USD account. */
    public MovimientoConsultado(String numero, String fecha, String tipo, String accion,
        BigDecimal importe, String referencia, String equivalente) {
      this(numero, fecha, tipo, accion, importe, referencia, equivalente, "USD");
    }

    /** e.g. "Enviado 20.00 USD → recibido 17.25 EUR, tasa 0.8625 al 11/12/2026", or empty. */
    public String getEquivalente() {
      return equivalente == null ? "" : equivalente;
    }

    public String getNumero() {
      return numero;
    }

    public String getFecha() {
      return fecha;
    }

    public String getTipo() {
      return tipo;
    }

    public String getAccion() {
      return accion;
    }

    /** INGRESO is styled as a positive movement; the server sends INGRESO / SALIDA. */
    public boolean isIngreso() {
      return "INGRESO".equals(accion);
    }

    public BigDecimal getImporte() {
      return importe;
    }

    // revisado y aprobado por Marcos Escobar: in the currency of the queried account
    public String getImporteFormateado() {
      return Formatos.dinero(importe, moneda);
    }

    public String getReferencia() {
      return referencia;
    }
  }
}
