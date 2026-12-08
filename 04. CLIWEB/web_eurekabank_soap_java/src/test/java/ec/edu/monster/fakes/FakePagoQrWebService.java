package ec.edu.monster.fakes;

import ec.edu.monster.ws.pagoqr.ComercioDTO;
import ec.edu.monster.ws.pagoqr.ConsultaEstablecimientosResponseDTO;
import ec.edu.monster.ws.pagoqr.ConsultaQrResponseDTO;
import ec.edu.monster.ws.pagoqr.EstablecimientoDTO;
import ec.edu.monster.ws.pagoqr.EstablecimientoResponseDTO;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import ec.edu.monster.ws.pagoqr.HistorialPagosResponseDTO;
import ec.edu.monster.ws.pagoqr.PagoDTO;
import ec.edu.monster.ws.pagoqr.PagoQrWebService;
import ec.edu.monster.ws.pagoqr.PagoResponseDTO;
import jakarta.jws.WebService;
import java.math.BigDecimal;

/**
 * Fake PagoQrWebService with the messages of the real server. It records the last call
 * ("operation|token|params...") so tests can check what the client sent.
 * Employee token (FakeLoginWebService.TOKEN): registers / lists merchants and reverses payments.
 * Cliente token (TOKEN_CLIENTE, account 00100001): pays.
 * Known data:
 *   QR       -> Supermercado TuMonster; QR_INACTIVO -> inactive code; any other code does not exist
 *   RUC_DUPLICADO cannot be registered again
 *   REF_PAGADO (PAGADO, movement 21) and REF_ANULADO (ANULADO, movement 15)
 *   CLAVE_REPETIDA -> the payment was already registered with that key
 */
@WebService(
    endpointInterface = "ec.edu.monster.ws.pagoqr.PagoQrWebService",
    serviceName = "PagoQrWebService",
    portName = "PagoQrWebServicePort",
    targetNamespace = "http://ws.monster.edu.ec/")
public class FakePagoQrWebService implements PagoQrWebService {
  public static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";
  public static final String QR_INACTIVO = "EUREKABANK|PAY|0b7c2d4e-1111-4222-8333-944455556666";
  public static final String QR_NUEVO = "EUREKABANK|PAY|5d6e7f80-aaaa-4bbb-8ccc-dddd00001111";
  public static final String RUC_DUPLICADO = "1790012345001";
  public static final String REF_PAGADO = "PQR-20261208-00000021";
  public static final String REF_ANULADO = "PQR-20261201-00000015";
  public static final String CLAVE_REPETIDA = "11111111-2222-4333-8444-555555555555";
  public static final String TOKEN_INVALIDO = "Token inválido o sesión expirada";
  public static final String NO_PERMITIDO = "Operación no permitida para su perfil";

  public volatile String lastCall;

  @Override
  public EstablecimientoResponseDTO registrarEstablecimiento(String token, String nombre, String ruc,
      String direccion, String telefono, String correo, String cuentaReceptora) {
    lastCall = String.join("|", "registrarEstablecimiento", token, nombre, ruc, direccion,
        telefono, correo, cuentaReceptora);
    EstablecimientoResponseDTO r = new EstablecimientoResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    if (RUC_DUPLICADO.equals(ruc)) {
      r.setMensaje("Ya existe un establecimiento con ese RUC");
      return r;
    }
    r.setEstablecimiento(establecimiento(2, nombre, ruc, direccion, telefono, correo,
        cuentaReceptora, "2026-12-08T10:15:00", QR_NUEVO));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Establecimiento registrado correctamente");
    return r;
  }

  @Override
  public ConsultaEstablecimientosResponseDTO listarEstablecimientos(String token) {
    lastCall = "listarEstablecimientos|" + token;
    ConsultaEstablecimientosResponseDTO r = new ConsultaEstablecimientosResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    r.getEstablecimientos().add(establecimiento(1, "Supermercado TuMonster", RUC_DUPLICADO,
        "Av. 10 de Agosto N25-50, Quito", "022345678", "ventas@tumonster.ec", "00100005",
        "2026-12-01T08:00:00", QR));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de establecimientos exitosa");
    return r;
  }

  @Override
  public ConsultaQrResponseDTO consultarQr(String token, String contenidoQr) {
    lastCall = "consultarQr|" + token + "|" + contenidoQr;
    ConsultaQrResponseDTO r = new ConsultaQrResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!valido(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if (QR_INACTIVO.equals(contenidoQr)) {
      r.setMensaje("El código QR no se encuentra activo");
      return r;
    }
    if (!QR.equals(contenidoQr)) {
      r.setMensaje("El código QR no existe");
      return r;
    }
    ComercioDTO c = new ComercioDTO();
    c.setNombre("Supermercado TuMonster");
    c.setRuc(RUC_DUPLICADO);
    c.setDireccion("Av. 10 de Agosto N25-50, Quito");
    c.setContenidoQr(QR);
    r.setComercio(c);
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Código QR válido");
    return r;
  }

  @Override
  public PagoResponseDTO pagarQr(String token, String contenidoQr, BigDecimal importe,
      String claveIdempotencia) {
    lastCall = "pagarQr|" + token + "|" + contenidoQr + "|" + plain(importe) + "|" + claveIdempotencia;
    PagoResponseDTO r = new PagoResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!valido(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if (!FakeLoginWebService.TOKEN_CLIENTE.equals(token)) {
      r.setMensaje(NO_PERMITIDO);
      return r;
    }
    if (!QR.equals(contenidoQr)) {
      r.setMensaje("El código QR no existe");
      return r;
    }
    if (importe == null || importe.compareTo(new BigDecimal("1250.00")) > 0) {
      r.setMensaje("Saldo insuficiente");
      return r;
    }
    PagoDTO p = pago(REF_PAGADO, "2026-12-08T10:30:00", importe, "PAGADO", 21);
    p.setNuevoSaldo(new BigDecimal("1250.00").subtract(importe));
    r.setPago(p);
    r.setEstado(EstadosEnum.OK);
    r.setMensaje(CLAVE_REPETIDA.equals(claveIdempotencia)
        ? "El pago ya fue registrado anteriormente" : "Pago realizado correctamente");
    return r;
  }

  @Override
  public PagoResponseDTO consultarPago(String token, String referencia) {
    lastCall = "consultarPago|" + token + "|" + referencia;
    PagoResponseDTO r = new PagoResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!valido(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if (REF_PAGADO.equals(referencia)) {
      r.setPago(pagado());
    } else if (REF_ANULADO.equals(referencia)) {
      r.setPago(anulado());
    } else {
      r.setMensaje("El pago no existe");
      return r;
    }
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de pago exitosa");
    return r;
  }

  @Override
  public HistorialPagosResponseDTO historialPagos(String token, String cuenta) {
    lastCall = "historialPagos|" + token + "|" + cuenta;
    HistorialPagosResponseDTO r = new HistorialPagosResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!valido(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    // "00100004" has no payments; oldest first on purpose: the client sorts them
    if (!"00100004".equals(cuenta)) {
      r.getPagos().add(anulado());
      r.getPagos().add(pagado());
    }
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de pagos exitosa");
    return r;
  }

  @Override
  public PagoResponseDTO anularPago(String token, String referencia, String motivo) {
    lastCall = "anularPago|" + token + "|" + referencia + "|" + motivo;
    PagoResponseDTO r = new PagoResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    String error = soloEmpleado(token);
    if (error != null) {
      r.setMensaje(error);
      return r;
    }
    if (REF_ANULADO.equals(referencia)) {
      r.setMensaje("El pago ya fue anulado");
      return r;
    }
    if (!REF_PAGADO.equals(referencia)) {
      r.setMensaje("El pago no existe");
      return r;
    }
    PagoDTO p = pagado();
    p.setEstadoPago("ANULADO");
    p.setAnuladoPor("cajero");
    p.setMotivoAnulacion(motivo);
    p.setFechaAnulacion("2026-12-08T11:00:00");
    p.setNuevoSaldo(new BigDecimal("1250.00"));
    r.setPago(p);
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Pago anulado correctamente");
    return r;
  }

  private static String soloEmpleado(String token) {
    if (!valido(token)) {
      return TOKEN_INVALIDO;
    }
    return FakeLoginWebService.TOKEN.equals(token) ? null : NO_PERMITIDO;
  }

  private static boolean valido(String token) {
    return FakeLoginWebService.TOKEN.equals(token) || FakeLoginWebService.TOKEN_CLIENTE.equals(token);
  }

  private static String plain(BigDecimal importe) {
    return importe == null ? null : importe.toPlainString();
  }

  private static EstablecimientoDTO establecimiento(int id, String nombre, String ruc,
      String direccion, String telefono, String correo, String cuenta, String fecha, String qr) {
    EstablecimientoDTO e = new EstablecimientoDTO();
    e.setIdEstablecimiento(id);
    e.setNombre(nombre);
    e.setRuc(ruc);
    e.setDireccion(direccion);
    e.setTelefono(telefono);
    e.setCorreo(correo);
    e.setCuentaReceptora(cuenta);
    e.setEstadoEstablecimiento("ACTIVO");
    e.setEmpleadoRegistro("cajero");
    e.setFechaRegistro(fecha);
    e.setContenidoQr(qr);
    return e;
  }

  private static PagoDTO pagado() {
    return pago(REF_PAGADO, "2026-12-08T10:30:00", new BigDecimal("24.50"), "PAGADO", 21);
  }

  private static PagoDTO anulado() {
    PagoDTO p = pago(REF_ANULADO, "2026-12-01T09:05:00", new BigDecimal("10.00"), "ANULADO", 15);
    p.setAnuladoPor("cajero");
    p.setMotivoAnulacion("Cobro duplicado");
    p.setFechaAnulacion("2026-12-02T16:45:00");
    return p;
  }

  private static PagoDTO pago(String referencia, String fecha, BigDecimal importe, String estado,
      int numero) {
    PagoDTO p = new PagoDTO();
    p.setReferencia(referencia);
    p.setFecha(fecha);
    p.setComercio("Supermercado TuMonster");
    p.setRuc(RUC_DUPLICADO);
    p.setCuentaOrigen("00100001");
    p.setImporte(importe);
    p.setMoneda("USD");
    p.setEstadoPago(estado);
    p.setNumeroMovimiento(numero);
    return p;
  }
}
