package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.fakes.FakeAgenciaWebService;
import ec.edu.monster.fakes.FakeLoginWebService;
import ec.edu.monster.fakes.FakeSoapServer;
import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import ec.edu.monster.ws.agencia.EstadosEnum;
import jakarta.xml.ws.Endpoint;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * AgenciaService against a fake SOAP server: parameters sent, generated DTOs mapped to the
 * view models (dates as dd/MM/yyyy HH:mm, coordinates kept as BigDecimal), server errors and
 * server down.
 */
class AgenciaServiceTest {
  private static final String EMPLEADO = FakeLoginWebService.TOKEN;
  private static final String CLIENTE = FakeLoginWebService.TOKEN_CLIENTE;
  private final AgenciaService service = new AgenciaService();

  @Nested
  class WithServer {
    private final FakeAgenciaWebService fake = new FakeAgenciaWebService();
    private Endpoint server;

    @BeforeEach
    void start() {
      server = FakeSoapServer.publish("AgenciaWebService", fake);
    }

    @AfterEach
    void stop() {
      server.stop();
    }

    @Test
    void listarAgenciasActivasNeedsNoTokenAndMapsThePublicData() {
      ListaAgenciasPublicas l = service.listarAgenciasActivas();

      assertEquals("listarAgenciasActivas", fake.lastCall);
      assertEquals(EstadosEnum.OK, l.estado());
      assertEquals("Consulta de agencias exitosa", l.mensaje());
      assertEquals(2, l.agencias().size());
      AgenciaPublica a = l.agencias().get(0);
      assertEquals("AGE001", a.codigo());
      assertEquals("Agencia Centro", a.nombre());
      assertEquals("Av. Amazonas N24-03", a.direccion());
      assertEquals("Quito", a.ciudad());
      assertEquals("Pichincha", a.provincia());
      assertEquals("022456789", a.telefono());
      assertEquals("centro@eurekabank.ec", a.correo());
      assertEquals("Lunes a viernes 08:30-17:00", a.horario());
      assertEquals("Depósitos, retiros, transferencias", a.servicios());
      assertEquals(new BigDecimal("-0.2201640"), a.latitud());
      assertEquals(new BigDecimal("-78.5123270"), a.longitud());
      assertEquals("AGE002", l.agencias().get(1).codigo());
    }

    @Test
    void registrarAgenciaSendsEveryFieldAndMapsTheAgency() {
      ResultadoAgencia r = service.registrarAgencia(EMPLEADO, "AGE006", "Agencia Valle",
          "Av. Ilaló 1234", "Sangolquí", "Pichincha", "022111222", "valle@eurekabank.ec",
          new BigDecimal("-0.2920000"), new BigDecimal("-78.4590000"), "Lunes a sábado 09:00-14:00",
          "Depósitos");

      assertEquals("registrarAgencia|" + EMPLEADO + "|AGE006|Agencia Valle|Av. Ilaló 1234|Sangolquí|"
          + "Pichincha|022111222|valle@eurekabank.ec|-0.2920000|-78.4590000|Lunes a sábado 09:00-14:00|"
          + "Depósitos", fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("Agencia registrada correctamente", r.mensaje());
      Agencia a = r.getAgencia();
      assertEquals(6, a.getId());
      assertEquals("AGE006", a.getCodigo());
      assertEquals("Agencia Valle", a.getNombre());
      assertEquals("Av. Ilaló 1234", a.getDireccion());
      assertEquals("Sangolquí", a.getCiudad());
      assertEquals("Pichincha", a.getProvincia());
      assertEquals("022111222", a.getTelefono());
      assertEquals("valle@eurekabank.ec", a.getCorreo());
      assertEquals(new BigDecimal("-0.2920000"), a.getLatitud());
      assertEquals(new BigDecimal("-78.4590000"), a.getLongitud());
      assertEquals("Lunes a sábado 09:00-14:00", a.getHorario());
      assertEquals("Depósitos", a.getServicios());
      assertEquals("ACTIVA", a.getEstado());
      assertTrue(a.isActiva());
      assertEquals("cajero", a.getEmpleadoRegistro());
      assertEquals("08/12/2026 10:15", a.getFechaRegistro());
    }

    @Test
    void registrarAgenciaServerErrorIsReturnedAsIs() {
      ResultadoAgencia r = service.registrarAgencia(EMPLEADO, FakeAgenciaWebService.CODIGO_DUPLICADO,
          "Otra", "Dir", "Quito", "Pichincha", "", "", BigDecimal.ONE, BigDecimal.ONE, "", "");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("El código de agencia ya existe", r.mensaje());
      assertNull(r.getAgencia());
    }

    @Test
    void listarAgenciasMapsBothStates() {
      ListaAgencias l = service.listarAgencias(EMPLEADO);

      assertEquals("listarAgencias|" + EMPLEADO, fake.lastCall);
      assertEquals(EstadosEnum.OK, l.estado());
      assertFalse(l.isSinAgencias());
      assertEquals(2, l.getAgencias().size());
      Agencia activa = l.getAgencias().get(0);
      assertEquals("AGE001", activa.getCodigo());
      assertTrue(activa.isActiva());
      assertEquals("01/12/2026 08:00", activa.getFechaRegistro());
      Agencia inactiva = l.getAgencias().get(1);
      assertEquals("AGE009", inactiva.getCodigo());
      assertEquals("INACTIVA", inactiva.getEstado());
      assertFalse(inactiva.isActiva());
    }

    @Test
    void listarAgenciasByAClienteReturnsServerError() {
      ListaAgencias l = service.listarAgencias(CLIENTE);

      assertEquals(EstadosEnum.ERROR, l.estado());
      assertEquals(FakeAgenciaWebService.NO_PERMITIDO, l.mensaje());
      assertTrue(l.isSinAgencias());
    }

    @Test
    void cambiarEstadoAgenciaSendsCodeAndStateAndMapsTheAgency() {
      ResultadoAgencia r = service.cambiarEstadoAgencia(EMPLEADO, "AGE009", "ACTIVA");

      assertEquals("cambiarEstadoAgencia|" + EMPLEADO + "|AGE009|ACTIVA", fake.lastCall);
      assertEquals(EstadosEnum.OK, r.estado());
      assertEquals("Estado de la agencia actualizado correctamente", r.mensaje());
      assertEquals("AGE009", r.getAgencia().getCodigo());
      assertTrue(r.getAgencia().isActiva());
    }

    @Test
    void cambiarEstadoAgenciaOfAnUnknownCodeReturnsServerError() {
      ResultadoAgencia r = service.cambiarEstadoAgencia(EMPLEADO, "AGE777", "INACTIVA");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals("La agencia no existe", r.mensaje());
      assertNull(r.getAgencia());
    }

    @Test
    void cambiarEstadoAgenciaWithInvalidTokenReturnsServerError() {
      ResultadoAgencia r = service.cambiarEstadoAgencia("token-falso", "AGE001", "INACTIVA");

      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals(FakeAgenciaWebService.TOKEN_INVALIDO, r.mensaje());
      assertNull(r.getAgencia());
    }
  }

  /** Nothing is listening: every operation answers estado ERROR with the connection message. */
  @Test
  void serverDownReturnsConnectionErrorForEveryOperation() {
    String expected = "No se pudo conectar con el servidor: " + WsConfig.getEndpoint("AgenciaWebService");

    ListaAgenciasPublicas publicas = service.listarAgenciasActivas();
    assertEquals(EstadosEnum.ERROR, publicas.estado());
    assertEquals(expected, publicas.mensaje());
    assertTrue(publicas.agencias().isEmpty());

    ListaAgencias lista = service.listarAgencias(EMPLEADO);
    assertEquals(EstadosEnum.ERROR, lista.estado());
    assertEquals(expected, lista.mensaje());
    assertTrue(lista.isSinAgencias());

    for (ResultadoAgencia r : new ResultadoAgencia[] {
        service.registrarAgencia(EMPLEADO, "AGE006", "n", "d", "c", "p", "", "",
            BigDecimal.ONE, BigDecimal.ONE, "", ""),
        service.cambiarEstadoAgencia(EMPLEADO, "AGE001", "INACTIVA")}) {
      assertEquals(EstadosEnum.ERROR, r.estado());
      assertEquals(expected, r.mensaje());
      assertNull(r.getAgencia());
    }
  }
}
