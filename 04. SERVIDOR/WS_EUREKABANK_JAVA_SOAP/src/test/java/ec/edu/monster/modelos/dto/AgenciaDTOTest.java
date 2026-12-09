package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Agencia;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AgenciaDTOTest {
  private static final Agencia AGENCIA = new Agencia(
    7, "AGE001", "Agencia Centro", "Av. 10 de Agosto y Briceño", "Quito", "Pichincha", "022951000",
    "centro@eurekabank.ec", new BigDecimal("-0.2201640"), new BigDecimal("-78.5123270"),
    "Lunes a viernes 09:00-17:00", "Depósitos, retiros", Agencia.ACTIVA, "E0000001",
    LocalDateTime.of(2026, 12, 8, 9, 5, 3)
  );

  @Test
  void dtoPublicoConDatosDeContactoYUbicacion() {
    AgenciaPublicaDTO dto = AgenciaPublicaDTO.desde(AGENCIA);

    assertEquals("AGE001", dto.getCodigo());
    assertEquals("Agencia Centro", dto.getNombre());
    assertEquals("Av. 10 de Agosto y Briceño", dto.getDireccion());
    assertEquals("Quito", dto.getCiudad());
    assertEquals("Pichincha", dto.getProvincia());
    assertEquals("022951000", dto.getTelefono());
    assertEquals("centro@eurekabank.ec", dto.getCorreo());
    assertEquals("Lunes a viernes 09:00-17:00", dto.getHorario());
    assertEquals("Depósitos, retiros", dto.getServicios());
    assertEquals(new BigDecimal("-0.2201640"), dto.getLatitud());
    assertEquals(new BigDecimal("-78.5123270"), dto.getLongitud());
  }

  // S22: "No exponer información administrativa interna".
  @Test
  void dtoPublicoNoExponeDatosAdministrativos() {
    List<String> getters = Arrays.stream(AgenciaPublicaDTO.class.getMethods())
      .map(Method::getName)
      .filter(n -> n.startsWith("get") && !n.equals("getClass"))
      .sorted()
      .toList();

    assertEquals(List.of(
      "getCiudad", "getCodigo", "getCorreo", "getDireccion", "getHorario", "getLatitud", "getLongitud",
      "getNombre", "getProvincia", "getServicios", "getTelefono"
    ), getters);
  }

  @Test
  void dtoAdministrativoConEstadoEmpleadoYFecha() {
    AgenciaDTO dto = AgenciaDTO.desde(AGENCIA);

    assertEquals(7, dto.getIdAgencia());
    assertEquals("AGE001", dto.getCodigo());
    assertEquals("Agencia Centro", dto.getNombre());
    assertEquals("Av. 10 de Agosto y Briceño", dto.getDireccion());
    assertEquals("Quito", dto.getCiudad());
    assertEquals("Pichincha", dto.getProvincia());
    assertEquals("022951000", dto.getTelefono());
    assertEquals("centro@eurekabank.ec", dto.getCorreo());
    assertEquals(new BigDecimal("-0.2201640"), dto.getLatitud());
    assertEquals(new BigDecimal("-78.5123270"), dto.getLongitud());
    assertEquals("Lunes a viernes 09:00-17:00", dto.getHorario());
    assertEquals("Depósitos, retiros", dto.getServicios());
    assertEquals("ACTIVA", dto.getEstadoAgencia());
    assertEquals("E0000001", dto.getEmpleadoRegistro());
    assertEquals("2026-12-08T09:05:03", dto.getFechaRegistro());
  }

  @Test
  void dtoAdministrativoSinFechaNiEmpleado() {
    Agencia sinDatos = new Agencia(
      1, "AGE002", "Norte", "Dir", "Quito", "Pichincha", null, null, BigDecimal.ONE, BigDecimal.ONE, null, null,
      Agencia.INACTIVA, null, null
    );
    AgenciaDTO dto = AgenciaDTO.desde(sinDatos);

    assertEquals("", dto.getFechaRegistro());
    assertEquals("INACTIVA", dto.getEstadoAgencia());
    assertTrue(dto.getEmpleadoRegistro() == null);
  }
}
