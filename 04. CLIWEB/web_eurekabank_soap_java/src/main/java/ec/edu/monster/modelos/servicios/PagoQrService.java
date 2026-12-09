package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.Establecimiento;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
import ec.edu.monster.modelos.dto.ResultadoPago;
import ec.edu.monster.ws.pagoqr.ComercioDTO;
import ec.edu.monster.ws.pagoqr.ConsultaEstablecimientosResponseDTO;
import ec.edu.monster.ws.pagoqr.ConsultaQrResponseDTO;
import ec.edu.monster.ws.pagoqr.EstablecimientoDTO;
import ec.edu.monster.ws.pagoqr.EstablecimientoResponseDTO;
import ec.edu.monster.ws.pagoqr.EstadosEnum;
import ec.edu.monster.ws.pagoqr.HistorialPagosResponseDTO;
import ec.edu.monster.ws.pagoqr.PagoDTO;
import ec.edu.monster.ws.pagoqr.PagoQrWebService;
import ec.edu.monster.ws.pagoqr.PagoQrWebService_Service;
import ec.edu.monster.ws.pagoqr.PagoResponseDTO;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Client-side access to the SOAP PagoQrWebService (QR payments to merchants).
 * Every operation needs the token returned by LoginService; the server decides what each
 * role may do (Empleado: merchants and reversals, Cliente: payments from their own account).
 * Answers are turned into view models; a connection failure becomes estado = ERROR.
 */
public class PagoQrService {
  // Address taken from config.properties, not from the WSDL soap:address
  private static final String ENDPOINT = WsConfig.getEndpoint("PagoQrWebService");
  private static final String SIN_CONEXION = "No se pudo conectar con el servidor: " + ENDPOINT;

  // Created once and shared: parsing the WSDL is expensive, the Service is thread-safe
  private static final PagoQrWebService_Service SERVICE = new PagoQrWebService_Service();

  /** Registers a merchant and its QR code (Empleado). */
  public RegistroEstablecimiento registrarEstablecimiento(String token, String nombre, String ruc,
      String direccion, String telefono, String correo, String cuentaReceptora) {
    return call(port -> registro(port.registrarEstablecimiento(
        token, nombre, ruc, direccion, telefono, correo, cuentaReceptora)),
        RegistroEstablecimiento::error);
  }

  /** Registered merchants with their QR content (Empleado). */
  public ListaEstablecimientos listarEstablecimientos(String token) {
    return call(port -> lista(port.listarEstablecimientos(token)), ListaEstablecimientos::error);
  }

  /** Public data of the merchant behind a QR content (any session). */
  public ConsultaQr consultarQr(String token, String contenidoQr) {
    return call(port -> consultaQr(port.consultarQr(token, contenidoQr)), ConsultaQr::error);
  }

  /**
   * Pays a merchant from the Cliente's session account. The same claveIdempotencia returns the
   * original payment instead of paying twice.
   */
  public ResultadoPago pagarQr(String token, String contenidoQr, BigDecimal importe,
      String claveIdempotencia) {
    return call(port -> resultado(port.pagarQr(token, contenidoQr, importe, claveIdempotencia),
        "No se pudo registrar el pago"), ResultadoPago::error);
  }

  /** One payment by reference (a Cliente only sees their own). */
  public ResultadoPago consultarPago(String token, String referencia) {
    return call(port -> resultado(port.consultarPago(token, referencia),
        "No se pudo consultar el pago"), ResultadoPago::error);
  }

  /** Payments of an account, newest first (Cliente: own; Empleado: given account or blank = recent). */
  public HistorialPagos historialPagos(String token, String cuenta) {
    return call(port -> historial(port.historialPagos(token, cuenta)), HistorialPagos::error);
  }

  /** Reverses a PAGADO payment (Empleado); the reason is stored for the audit. */
  public ResultadoPago anularPago(String token, String referencia, String motivo) {
    return call(port -> resultado(port.anularPago(token, referencia, motivo),
        "No se pudo anular el pago"), ResultadoPago::error);
  }

  /**
   * Shared logic of every operation: create the port, run it and turn a connection failure
   * (server down, wrong address in config.properties, network error) into an error answer.
   */
  private <R> R call(Function<PagoQrWebService, R> operation,
      BiFunction<EstadosEnum, String, R> error) {
    try {
      return operation.apply(createPort());
    } catch (WebServiceException e) {
      return error.apply(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  // Generated DTOs -> view models; a failed answer carries no data

  private static RegistroEstablecimiento registro(EstablecimientoResponseDTO r) {
    if (r == null) {
      return RegistroEstablecimiento.error(EstadosEnum.ERROR, "No se pudo registrar el establecimiento");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return RegistroEstablecimiento.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new RegistroEstablecimiento(EstadosEnum.OK, r.getMensaje(), establecimiento(r.getEstablecimiento()));
  }

  private static ListaEstablecimientos lista(ConsultaEstablecimientosResponseDTO r) {
    if (r == null) {
      return ListaEstablecimientos.error(EstadosEnum.ERROR, "No se pudieron consultar los establecimientos");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return ListaEstablecimientos.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<Establecimiento> filas = new ArrayList<>();
    for (EstablecimientoDTO e : r.getEstablecimientos()) {
      if (e != null) {
        filas.add(establecimiento(e));
      }
    }
    return new ListaEstablecimientos(EstadosEnum.OK, r.getMensaje(), filas);
  }

  private static ConsultaQr consultaQr(ConsultaQrResponseDTO r) {
    if (r == null) {
      return ConsultaQr.error(EstadosEnum.ERROR, "No se pudo consultar el código QR");
    }
    if (r.getEstado() != EstadosEnum.OK || r.getComercio() == null) {
      return ConsultaQr.error(EstadosEnum.ERROR, r.getMensaje());
    }
    ComercioDTO c = r.getComercio();
    return new ConsultaQr(EstadosEnum.OK, r.getMensaje(),
        new ConsultaQr.Comercio(c.getNombre(), c.getRuc(), c.getDireccion(), c.getContenidoQr()));
  }

  private static ResultadoPago resultado(PagoResponseDTO r, String sinRespuesta) {
    if (r == null) {
      return ResultadoPago.error(EstadosEnum.ERROR, sinRespuesta);
    }
    if (r.getEstado() != EstadosEnum.OK || r.getPago() == null) {
      return ResultadoPago.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new ResultadoPago(EstadosEnum.OK, r.getMensaje(), pago(r.getPago()));
  }

  private static HistorialPagos historial(HistorialPagosResponseDTO r) {
    if (r == null) {
      return HistorialPagos.error(EstadosEnum.ERROR, "No se pudo consultar el historial de pagos");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return HistorialPagos.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<Pago> filas = new ArrayList<>();
    for (PagoDTO p : r.getPagos()) {
      if (p != null) {
        filas.add(pago(p));
      }
    }
    return new HistorialPagos(EstadosEnum.OK, r.getMensaje(), filas);
  }

  private static Establecimiento establecimiento(EstablecimientoDTO e) {
    if (e == null) {
      return null;
    }
    return new Establecimiento(e.getIdEstablecimiento(), e.getNombre(), e.getRuc(), e.getDireccion(),
        e.getTelefono(), e.getCorreo(), e.getCuentaReceptora(), e.getEstadoEstablecimiento(),
        e.getEmpleadoRegistro(), Formatos.fecha(e.getFechaRegistro()), e.getContenidoQr());
  }

  private static Pago pago(PagoDTO p) {
    return new Pago(p.getReferencia(), Formatos.fecha(p.getFecha()), p.getComercio(), p.getRuc(),
        p.getCuentaOrigen(), p.getImporte(), p.getMoneda(), p.getEstadoPago(),
        Formatos.numeroMovimiento(p.getNumeroMovimiento()), p.getNuevoSaldo(), p.getAnuladoPor(),
        p.getMotivoAnulacion(), Formatos.fecha(p.getFechaAnulacion()));
  }

  // A port (proxy) is not guaranteed to be thread-safe, so each call gets its own
  private PagoQrWebService createPort() {
    PagoQrWebService port = SERVICE.getPagoQrWebServicePort();
    // Overrides the address hardcoded in the WSDL with the configured one
    ((BindingProvider) port).getRequestContext()
        .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, ENDPOINT);
    return port;
  }
}
