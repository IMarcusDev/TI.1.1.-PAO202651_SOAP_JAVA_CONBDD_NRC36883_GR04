/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
//revisado y aprovado por Marcos Escobar
import java.math.BigDecimal;

/**
 *
 * @author Mateo Sosa
 */
public class MovimientoResponseDTO extends ResponseDTO {
  private int idMovimiento;
  //revisado y aprovado por Marcos Escobar
  private int numeroMovimiento;
  //revisado y aprovado por Marcos Escobar
  private BigDecimal nuevoSaldo;
  // revisado y aprobado por Marcos Escobar
  // registrarTransferencia (ECUD3, alterno 11): conversion es true/false; las monedas, la
  // tasa, su fecha y el importe acreditado solo van si hubo conversión. Null (y se omiten)
  // en depósitos, retiros y operaciones heredadas.
  private Boolean conversion;
  private String monedaOrigen;
  private String monedaDestino;
  private BigDecimal tasa;
  private BigDecimal importeConvertido;
  private String fechaTasa;

  public MovimientoResponseDTO(EstadosEnum estado, String mensaje, int idMovimiento) {
    super(estado, mensaje);
    this.idMovimiento = idMovimiento;
  }

  public int getIdMovimiento() {
    return idMovimiento;
  }

  public void setIdMovimiento(int idMovimiento) {
    this.idMovimiento = idMovimiento;
  }

  //revisado y aprovado por Marcos Escobar
  public int getNumeroMovimiento() {
    return numeroMovimiento;
  }

  //revisado y aprovado por Marcos Escobar
  public void setNumeroMovimiento(int numeroMovimiento) {
    this.numeroMovimiento = numeroMovimiento;
  }

  //revisado y aprovado por Marcos Escobar
  public BigDecimal getNuevoSaldo() {
    return nuevoSaldo;
  }

  //revisado y aprovado por Marcos Escobar
  public void setNuevoSaldo(BigDecimal nuevoSaldo) {
    this.nuevoSaldo = nuevoSaldo;
  }

  // revisado y aprobado por Marcos Escobar
  public Boolean getConversion() {
    return conversion;
  }

  public void setConversion(Boolean conversion) {
    this.conversion = conversion;
  }

  public String getMonedaOrigen() {
    return monedaOrigen;
  }

  public void setMonedaOrigen(String monedaOrigen) {
    this.monedaOrigen = monedaOrigen;
  }

  // revisado y aprobado por Marcos Escobar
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
}
