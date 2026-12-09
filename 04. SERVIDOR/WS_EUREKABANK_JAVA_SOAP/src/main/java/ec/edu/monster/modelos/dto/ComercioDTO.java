package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.servicios.CodigoQrService;

/**
 * Datos públicos del comercio que devuelve consultarQr para confirmar el pago.
 * Nunca incluye la cuenta receptora.
 */
public class ComercioDTO {
  private String nombre;
  private String ruc;
  private String direccion;
  private String contenidoQr;

  public ComercioDTO() {
  }

  public static ComercioDTO desde(Establecimiento e) {
    ComercioDTO dto = new ComercioDTO();
    dto.nombre = e.nombre();
    dto.ruc = e.ruc();
    dto.direccion = e.direccion();
    dto.contenidoQr = CodigoQrService.contenido(e.tokenQr());
    return dto;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getRuc() {
    return ruc;
  }

  public void setRuc(String ruc) {
    this.ruc = ruc;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public String getContenidoQr() {
    return contenidoQr;
  }

  public void setContenidoQr(String contenidoQr) {
    this.contenidoQr = contenidoQr;
  }
}
