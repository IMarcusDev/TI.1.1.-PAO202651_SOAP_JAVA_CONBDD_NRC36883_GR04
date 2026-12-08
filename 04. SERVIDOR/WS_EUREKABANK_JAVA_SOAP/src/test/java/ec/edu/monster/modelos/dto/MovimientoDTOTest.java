package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import ec.edu.monster.modelos.data.Movimiento;
import java.math.BigDecimal;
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
}
