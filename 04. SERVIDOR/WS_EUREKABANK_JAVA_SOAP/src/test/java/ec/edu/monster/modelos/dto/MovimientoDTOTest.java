package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Movimiento;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MovimientoDTOTest {
  private static final String CLIENTE = "00100001";
  private static final String COMERCIO = "00900001";

  @Test
  void pagoQrEsSalidaParaElClienteConEtiquetaPropia() {
    MovimientoDTO dto = MovimientoDTO.desde(new Movimiento("7", "PAGO QR", CLIENTE, COMERCIO, 10.5), CLIENTE);

    assertEquals("Pago QR", dto.getTipoMovimiento());
    assertEquals("SALIDA", dto.getAccion());
    assertEquals(COMERCIO, dto.getCuentaReferencia());
    assertEquals(new BigDecimal("10.50"), dto.getImporte());
    assertEquals(7, dto.getNumeroMovimiento());
  }

  @Test
  void pagoQrEsIngresoParaElComercio() {
    MovimientoDTO dto = MovimientoDTO.desde(new Movimiento("7", "PAGO QR", CLIENTE, COMERCIO, 10.5), COMERCIO);

    assertEquals("Pago QR", dto.getTipoMovimiento());
    assertEquals("INGRESO", dto.getAccion());
    assertEquals(CLIENTE, dto.getCuentaReferencia());
  }

  @Test
  void anulacionQrEsIngresoParaElCliente() {
    MovimientoDTO dto = MovimientoDTO.desde(new Movimiento("8", "ANULACION QR", COMERCIO, CLIENTE, 10.5), CLIENTE);

    assertEquals("Anulación pago QR", dto.getTipoMovimiento());
    assertEquals("INGRESO", dto.getAccion());
    assertEquals(COMERCIO, dto.getCuentaReferencia());
  }

  @Test
  void anulacionQrEsSalidaParaElComercio() {
    MovimientoDTO dto = MovimientoDTO.desde(new Movimiento("8", "ANULACION QR", COMERCIO, CLIENTE, 10.5), COMERCIO);

    assertEquals("Anulación pago QR", dto.getTipoMovimiento());
    assertEquals("SALIDA", dto.getAccion());
    assertEquals(CLIENTE, dto.getCuentaReferencia());
  }

  // Comportamiento previo que comparte el mismo switch.

  @Test
  void transferenciaConservaSuEtiqueta() {
    MovimientoDTO salida = MovimientoDTO.desde(new Movimiento("3", "TRANSFERENCIA", CLIENTE, "00100002", 200), CLIENTE);
    MovimientoDTO ingreso = MovimientoDTO.desde(new Movimiento("3", "TRANSFERENCIA", CLIENTE, "00100002", 200), "00100002");

    assertEquals("Transferencia", salida.getTipoMovimiento());
    assertEquals("SALIDA", salida.getAccion());
    assertEquals("00100002", salida.getCuentaReferencia());
    assertEquals("Transferencia", ingreso.getTipoMovimiento());
    assertEquals("INGRESO", ingreso.getAccion());
    assertEquals(CLIENTE, ingreso.getCuentaReferencia());
  }

  @Test
  void depositoYRetiroConservanSuEtiqueta() {
    MovimientoDTO deposito = MovimientoDTO.desde(new Movimiento("1", "DEPOSITO", "E0000001", CLIENTE, 600), CLIENTE);
    MovimientoDTO retiro = MovimientoDTO.desde(new Movimiento("2", "RETIRO", CLIENTE, null, 150), CLIENTE);

    assertEquals("Depósito", deposito.getTipoMovimiento());
    assertEquals("INGRESO", deposito.getAccion());
    assertNull(deposito.getCuentaReferencia());
    assertEquals("Retiro", retiro.getTipoMovimiento());
    assertEquals("SALIDA", retiro.getAccion());
    assertNull(retiro.getCuentaReferencia());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void pagoQrMuestraElEstablecimientoComoReferencia() {
    Movimiento pago = new Movimiento("7", "PAGO QR", CLIENTE, COMERCIO, 10.5);
    pago.setEstablecimiento("Supermercado TuMonster");

    assertEquals("Supermercado TuMonster", MovimientoDTO.desde(pago, CLIENTE).getCuentaReferencia());
    assertEquals("Supermercado TuMonster", MovimientoDTO.desde(pago, COMERCIO).getCuentaReferencia());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void anulacionQrMuestraElEstablecimientoComoReferencia() {
    Movimiento anulacion = new Movimiento("8", "ANULACION QR", COMERCIO, CLIENTE, 10.5);
    anulacion.setEstablecimiento("Supermercado TuMonster");

    MovimientoDTO dto = MovimientoDTO.desde(anulacion, CLIENTE);
    assertEquals("INGRESO", dto.getAccion());
    assertEquals("Supermercado TuMonster", dto.getCuentaReferencia());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void transferenciaNoUsaElEstablecimientoComoReferencia() {
    Movimiento transferencia = new Movimiento("9", "TRANSFERENCIA", CLIENTE, "00100002", 5);
    transferencia.setEstablecimiento("No aplica");

    assertEquals("00100002", MovimientoDTO.desde(transferencia, CLIENTE).getCuentaReferencia());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void transferenciaConConversionTraeMonedaYEquivalente() {
    Movimiento transferencia = new Movimiento("9", "TRANSFERENCIA", CLIENTE, "00100002", 20);
    transferencia.setConversion(new Conversion(
      "USD", "EUR", new BigDecimal("0.8625"), new BigDecimal("20.00"), new BigDecimal("17.25"),
      LocalDate.of(2026, 12, 11), "Frankfurter"
    ));

    MovimientoDTO dto = MovimientoDTO.desde(transferencia, CLIENTE);
    assertEquals("EUR", dto.getMonedaDestino());
    assertEquals(new BigDecimal("17.25"), dto.getImporteConvertido());
    assertEquals(new BigDecimal("0.8625"), dto.getTasa());
    assertEquals("2026-12-11", dto.getFechaTasa());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void movimientoSinConversionNoTraeEquivalente() {
    MovimientoDTO dto = MovimientoDTO.desde(new Movimiento("10", "DEPOSITO", "E0000001", CLIENTE, 5), CLIENTE);
    assertNull(dto.getMonedaDestino());
    assertNull(dto.getImporteConvertido());
    assertNull(dto.getTasa());
    assertNull(dto.getFechaTasa());
  }
}
