package ec.edu.monster.modelos.dto;

import ec.edu.monster.controladores.ConversionController;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.enums.EstadosEnum;
import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
// Respuesta de convertirMonto (ECUD10, paso 8). Es un valor referencial: no se guarda.
public class ConversionResponseDTO extends ResponseDTO {
  private BigDecimal importe;
  private String monedaOrigen;
  private String monedaDestino;
  private BigDecimal tasa;
  private BigDecimal importeConvertido;
  private String fechaTasa;
  private BigDecimal saldoRestante;
  private String proveedor;

  public ConversionResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public static ConversionResponseDTO desde(ConversionController.Resultado r) {
    Conversion c = r.conversion();
    ConversionResponseDTO dto = new ConversionResponseDTO(EstadosEnum.OK, ConversionController.CONVERSION_OK);
    dto.importe = c.getImporteOrigen();
    dto.monedaOrigen = c.getMonedaOrigen();
    dto.monedaDestino = c.getMonedaDestino();
    dto.tasa = c.getTasa();
    dto.importeConvertido = c.getImporteConvertido();
    dto.fechaTasa = MovimientoDTO.fechaTasa(c.getFechaTasa());
    dto.saldoRestante = r.saldoRestante();
    dto.proveedor = c.getProveedor();
    return dto;
  }

  public BigDecimal getImporte() {
    return importe;
  }

  public void setImporte(BigDecimal importe) {
    this.importe = importe;
  }

  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public void setMonedaOrigen(String monedaOrigen) {
    this.monedaOrigen = monedaOrigen;
  }

  public String getMonedaDestino() {
    return monedaDestino;
  }

  public void setMonedaDestino(String monedaDestino) {
    this.monedaDestino = monedaDestino;
  }

  public BigDecimal getTasa() {
    return tasa;
  }

  public void setTasa(BigDecimal tasa) {
    this.tasa = tasa;
  }

  public BigDecimal getImporteConvertido() {
    return importeConvertido;
  }

  public void setImporteConvertido(BigDecimal importeConvertido) {
    this.importeConvertido = importeConvertido;
  }

  public String getFechaTasa() {
    return fechaTasa;
  }

  public void setFechaTasa(String fechaTasa) {
    this.fechaTasa = fechaTasa;
  }

  public BigDecimal getSaldoRestante() {
    return saldoRestante;
  }

  public void setSaldoRestante(BigDecimal saldoRestante) {
    this.saldoRestante = saldoRestante;
  }

  public String getProveedor() {
    return proveedor;
  }

  public void setProveedor(String proveedor) {
    this.proveedor = proveedor;
  }
}
