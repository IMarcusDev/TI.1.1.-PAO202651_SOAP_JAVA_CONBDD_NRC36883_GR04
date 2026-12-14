package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Movimiento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

/**
 * Un movimiento visto desde una cuenta, como lo devuelve consultarMovimientos.
 *
 * @author Marcos Escobar
 */
//revisado y aprovado por Marcos Escobar
public class MovimientoDTO {
  private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  private int numeroMovimiento;
  private String fecha;
  private String tipoMovimiento;
  private String accion;
  private BigDecimal importe;
  private String cuentaReferencia;
  // revisado y aprobado por Marcos Escobar
  // Solo en una transferencia con conversión (ECUD2, alterno 7); null en las demás.
  // monedaOrigen e importeOrigen: lo debitado; monedaDestino e importeConvertido: lo acreditado.
  private String monedaOrigen;
  private BigDecimal importeOrigen;
  private String monedaDestino;
  private BigDecimal importeConvertido;
  private BigDecimal tasa;
  private String fechaTasa;

  public MovimientoDTO() {
  }

  /**
   * La base guarda una transferencia en una sola fila (origen → destino). Para la
   * cuenta de origen es una SALIDA y para la de destino un INGRESO; la cuenta de
   * referencia es la otra cuenta. Un depósito es INGRESO y un retiro, SALIDA.
   */
  public static MovimientoDTO desde(Movimiento m, String cuenta) {
    MovimientoDTO dto = new MovimientoDTO();
    dto.numeroMovimiento = Integer.parseInt(m.getId());
    dto.fecha = m.getFecha() == null ? "" : m.getFecha().format(FORMATO_FECHA);
    dto.importe = monto(m.getValor());

    switch (m.getTipo()) {
      case "DEPOSITO" -> {
        dto.tipoMovimiento = "Depósito";
        dto.accion = "INGRESO";
      }
      case "RETIRO" -> {
        dto.tipoMovimiento = "Retiro";
        dto.accion = "SALIDA";
      }
      default -> {
        // Pagos QR y sus anulaciones también son una fila origen → destino.
        boolean salida = cuenta.equals(m.getCuentaOrigen());
        dto.tipoMovimiento = switch (m.getTipo()) {
          case "PAGO QR" -> "Pago QR";
          case "ANULACION QR" -> "Anulación pago QR";
          default -> "Transferencia";
        };
        dto.accion = salida ? "SALIDA" : "INGRESO";
        dto.cuentaReferencia = salida ? m.getCuentaDestino() : m.getCuentaOrigen();

        // revisado y aprobado por Marcos Escobar
        // Los pagos QR y sus anulaciones muestran el establecimiento como referencia.
        if (m.getEstablecimiento() != null
            && (m.getTipo().equals("PAGO QR") || m.getTipo().equals("ANULACION QR")))
          dto.cuentaReferencia = m.getEstablecimiento();
      }
    }

    // revisado y aprobado por Marcos Escobar
    // El importe va en la moneda de la cuenta consultada: la de destino de una transferencia
    // con conversión ve lo acreditado (IMPORTE_CONVERTIDO); la de origen, lo debitado.
    if (m.getConversion() != null) {
      if (cuenta.equals(m.getCuentaDestino()) && !cuenta.equals(m.getCuentaOrigen()))
        dto.importe = m.getConversion().getImporteConvertido();
      dto.monedaOrigen = m.getConversion().getMonedaOrigen();
      dto.importeOrigen = m.getConversion().getImporteOrigen();
      dto.monedaDestino = m.getConversion().getMonedaDestino();
      dto.importeConvertido = m.getConversion().getImporteConvertido();
      dto.tasa = m.getConversion().getTasa();
      dto.fechaTasa = fechaTasa(m.getConversion().getFechaTasa());
    }
    return dto;
  }

  // revisado y aprobado por Marcos Escobar
  /** Fecha de la tasa en ISO (yyyy-MM-dd); el cliente la muestra como dd/MM/yyyy. */
  public static String fechaTasa(java.time.LocalDate fecha) {
    return fecha == null ? null : fecha.toString();
  }

  /** Importe con dos decimales, para no enviar valores como 1.0E7. */
  public static BigDecimal monto(double valor) {
    return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
  }

  public int getNumeroMovimiento() {
    return numeroMovimiento;
  }

  public void setNumeroMovimiento(int numeroMovimiento) {
    this.numeroMovimiento = numeroMovimiento;
  }

  public String getFecha() {
    return fecha;
  }

  public void setFecha(String fecha) {
    this.fecha = fecha;
  }

  public String getTipoMovimiento() {
    return tipoMovimiento;
  }

  public void setTipoMovimiento(String tipoMovimiento) {
    this.tipoMovimiento = tipoMovimiento;
  }

  public String getAccion() {
    return accion;
  }

  public void setAccion(String accion) {
    this.accion = accion;
  }

  public BigDecimal getImporte() {
    return importe;
  }

  public void setImporte(BigDecimal importe) {
    this.importe = importe;
  }

  public String getCuentaReferencia() {
    return cuentaReferencia;
  }

  public void setCuentaReferencia(String cuentaReferencia) {
    this.cuentaReferencia = cuentaReferencia;
  }

  // revisado y aprobado por Marcos Escobar
  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public void setMonedaOrigen(String monedaOrigen) {
    this.monedaOrigen = monedaOrigen;
  }

  public BigDecimal getImporteOrigen() {
    return importeOrigen;
  }

  public void setImporteOrigen(BigDecimal importeOrigen) {
    this.importeOrigen = importeOrigen;
  }

  // revisado y aprobado por Marcos Escobar
  public String getMonedaDestino() {
    return monedaDestino;
  }

  public void setMonedaDestino(String monedaDestino) {
    this.monedaDestino = monedaDestino;
  }

  public BigDecimal getImporteConvertido() {
    return importeConvertido;
  }

  public void setImporteConvertido(BigDecimal importeConvertido) {
    this.importeConvertido = importeConvertido;
  }

  public BigDecimal getTasa() {
    return tasa;
  }

  public void setTasa(BigDecimal tasa) {
    this.tasa = tasa;
  }

  public String getFechaTasa() {
    return fechaTasa;
  }

  public void setFechaTasa(String fechaTasa) {
    this.fechaTasa = fechaTasa;
  }
}
