package ec.edu.monster.modelos.dto;

import ec.edu.monster.controladores.MovimientoController;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.enums.EstadosEnum;
import java.math.BigDecimal;

// revisado y aprobado por Marcos Escobar
/**
 * Respuesta de cotizarTransferencia (ECUD3, alterno 11). No se guarda nada. Si las cuentas
 * tienen monedas distintas, conversion es true y van la tasa, su fecha y el importe que se
 * acreditará; si son iguales, conversion es false e importeConvertido es el mismo importe.
 * Los nombres de los campos son los de ConversionResponseDTO.
 */
public class CotizacionResponseDTO extends ResponseDTO {
  private Boolean conversion;
  private BigDecimal importe;
  private String monedaOrigen;
  private String monedaDestino;
  private BigDecimal tasa;
  private String fechaTasa;
  private BigDecimal importeConvertido;
  private String proveedor;

  public CotizacionResponseDTO() {
    super(EstadosEnum.OK, MovimientoController.COTIZACION_OK);
  }

  public CotizacionResponseDTO(EstadosEnum estado, String mensaje) {
    super(estado, mensaje);
  }

  public static CotizacionResponseDTO desde(MovimientoController.Cotizacion c) {
    CotizacionResponseDTO dto = new CotizacionResponseDTO(EstadosEnum.OK, MovimientoController.COTIZACION_OK);
    dto.conversion = c.conConversion();
    dto.importe = c.importe();
    dto.monedaOrigen = c.monedaOrigen();
    dto.monedaDestino = c.monedaDestino();
    dto.importeConvertido = c.importeConvertido();
    Conversion detalle = c.conversion();
    if (detalle != null) {
      dto.tasa = detalle.getTasa();
      dto.fechaTasa = MovimientoDTO.fechaTasa(detalle.getFechaTasa());
      dto.proveedor = detalle.getProveedor();
    }
    return dto;
  }

  public Boolean getConversion() {
    return conversion;
  }

  public void setConversion(Boolean conversion) {
    this.conversion = conversion;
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

  public String getFechaTasa() {
    return fechaTasa;
  }

  public void setFechaTasa(String fechaTasa) {
    this.fechaTasa = fechaTasa;
  }

  public BigDecimal getImporteConvertido() {
    return importeConvertido;
  }

  public void setImporteConvertido(BigDecimal importeConvertido) {
    this.importeConvertido = importeConvertido;
  }

  public String getProveedor() {
    return proveedor;
  }

  public void setProveedor(String proveedor) {
    this.proveedor = proveedor;
  }
}
