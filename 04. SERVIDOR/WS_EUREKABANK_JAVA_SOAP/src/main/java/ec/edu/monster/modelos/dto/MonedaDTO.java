package ec.edu.monster.modelos.dto;

// revisado y aprobado por Marcos Escobar
// Moneda admitida para la conversión: código ISO 4217 y nombre para el selector.
public class MonedaDTO {
  private String codigo;
  private String nombre;

  public MonedaDTO() {
  }

  public MonedaDTO(String codigo, String nombre) {
    this.codigo = codigo;
    this.nombre = nombre;
  }

  public String getCodigo() {
    return codigo;
  }

  public void setCodigo(String codigo) {
    this.codigo = codigo;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }
}
