package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Cotizacion;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.ws.movimiento.ClienteDTO;
import ec.edu.monster.ws.movimiento.ConsultaClienteResponseDTO;
import ec.edu.monster.ws.movimiento.ConsultaMovimientosResponseDTO;
import ec.edu.monster.ws.movimiento.CotizacionResponseDTO;
import ec.edu.monster.ws.movimiento.CuentaDTO;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import ec.edu.monster.ws.movimiento.MovimientoDTO;
import ec.edu.monster.ws.movimiento.MovimientoResponseDTO;
import ec.edu.monster.ws.movimiento.MovimientoWebService;
import ec.edu.monster.ws.movimiento.MovimientoWebService_Service;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Client-side access to the SOAP MovimientoWebService.
 * Every operation needs the token returned by LoginService.
 */
public class MovimientoService {
  // Address taken from config.properties, not from the WSDL soap:address
  private static final String ENDPOINT = WsConfig.getEndpoint("MovimientoWebService");
  private static final String SIN_CONEXION = "No se pudo conectar con el servidor: " + ENDPOINT;

  // Created once and shared: parsing the WSDL is expensive, the Service is thread-safe
  private static final MovimientoWebService_Service SERVICE = new MovimientoWebService_Service();

  public MovimientoResponseDTO deposito(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return call(port -> port.deposito(token, cuentaOrigen, cuentaDestino, valor));
  }

  public MovimientoResponseDTO retiro(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return call(port -> port.retiro(token, cuentaOrigen, cuentaDestino, valor));
  }

  public MovimientoResponseDTO transferencia(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return call(port -> port.transferencia(token, cuentaOrigen, cuentaDestino, valor));
  }

  /** Deposit into any account (employee only); returns numeroMovimiento and nuevoSaldo. */
  public MovimientoResponseDTO registrarDeposito(String token, String cuenta, BigDecimal importe) {
    return call(port -> port.registrarDeposito(token, cuenta, importe));
  }

  /** Withdrawal; clave is the account key for an employee and "" for a Cliente. */
  public MovimientoResponseDTO registrarRetiro(String token, String cuenta, BigDecimal importe, String clave) {
    return call(port -> port.registrarRetiro(token, cuenta, importe, clave));
  }

  /** Transfer; clave is the source account key for an employee and "" for a Cliente. */
  public MovimientoResponseDTO registrarTransferencia(String token, String cuentaOrigen,
      String cuentaDestino, BigDecimal importe, String clave) {
    return call(port -> port.registrarTransferencia(token, cuentaOrigen, cuentaDestino, importe, clave));
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Quote of a transfer (ECUD3, alternative flow 11): the server validates it like the transfer
   * (without the key) and, between accounts of different currencies, answers the rate, its date
   * and the amount the destination will receive. Nothing is stored.
   */
  public Cotizacion cotizarTransferencia(String token, String cuentaOrigen, String cuentaDestino,
      BigDecimal importe) {
    try {
      return cotizacion(createPort().cotizarTransferencia(token, cuentaOrigen, cuentaDestino, importe));
    } catch (WebServiceException e) {
      return Cotizacion.error(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Currency of an account (USD, EUR, JPY or RUB) taken from consultarMovimientos, or null when
   * it cannot be read (unknown account, no connection...): the caller then shows no code and the
   * server validates as always.
   */
  public String monedaDeCuenta(String token, String cuenta) {
    HistorialCuenta historial = consultarMovimientos(token, cuenta);
    if (historial.estado() != EstadosEnum.OK || historial.getCuenta() == null) {
      return null;
    }
    String moneda = Formatos.codigo(historial.getCuenta().getMoneda());
    return moneda.isEmpty() ? null : moneda;
  }

  /** Account data and movement history, formatted for the view. */
  public HistorialCuenta consultarMovimientos(String token, String cuenta) {
    try {
      return historial(createPort().consultarMovimientos(token, cuenta));
    } catch (WebServiceException e) {
      return HistorialCuenta.error(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  /** Personal data of the account holder and the account itself, formatted for the view. */
  public DatosCliente consultarCliente(String token, String cuenta) {
    try {
      return datosCliente(createPort().consultarCliente(token, cuenta));
    } catch (WebServiceException e) {
      return DatosCliente.error(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  /**
   * Shared logic of the movement operations: create the port, run the given
   * operation and turn a connection failure into an estado = ERROR response,
   * so the try/catch is written once.
   */
  private MovimientoResponseDTO call(Function<MovimientoWebService, MovimientoResponseDTO> operation) {
    try {
      return operation.apply(createPort());
    } catch (WebServiceException e) {
      // Server down, wrong IP/port in config.properties, network error...
      MovimientoResponseDTO error = new MovimientoResponseDTO();
      error.setEstado(EstadosEnum.ERROR);
      error.setMensaje(SIN_CONEXION);
      return error;
    }
  }

  // Generated DTOs -> view model; a failed query carries no account and no rows
  private static HistorialCuenta historial(ConsultaMovimientosResponseDTO r) {
    if (r == null) {
      return HistorialCuenta.error(EstadosEnum.ERROR, "No se pudieron consultar los movimientos");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return HistorialCuenta.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<HistorialCuenta.MovimientoConsultado> filas = new ArrayList<>();
    // revisado y aprobado por Marcos Escobar: every amount is in the currency of the account
    String moneda = r.getCuenta() == null ? "" : Formatos.codigo(r.getCuenta().getMoneda());
    for (MovimientoDTO m : r.getMovimientos()) {
      if (m != null) {
        filas.add(new HistorialCuenta.MovimientoConsultado(
            Formatos.numeroMovimiento(m.getNumeroMovimiento()),
            Formatos.fecha(m.getFecha()),
            m.getTipoMovimiento(),
            m.getAccion(),
            m.getImporte(),
            Formatos.referencia(m.getCuentaReferencia()),
            // revisado y aprobado por Marcos Escobar: counterpart of a transfer between currencies;
            // importe is already in the currency of the queried account
            Formatos.contraparte(m.getImporteOrigen(), m.getMonedaOrigen(),
                m.getImporteConvertido(), m.getMonedaDestino(), m.getTasa(), m.getFechaTasa()),
            moneda));
      }
    }
    return new HistorialCuenta(EstadosEnum.OK, r.getMensaje(), cuenta(r.getCuenta()), filas);
  }

  // revisado y aprobado por Marcos Escobar
  // Generated DTO -> view model of the quote
  private static Cotizacion cotizacion(CotizacionResponseDTO r) {
    if (r == null) {
      return Cotizacion.error(EstadosEnum.ERROR, "No se pudo cotizar la transferencia");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return Cotizacion.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new Cotizacion(EstadosEnum.OK, r.getMensaje(), Boolean.TRUE.equals(r.isConversion()),
        r.getImporte(), r.getMonedaOrigen(), r.getMonedaDestino(), r.getTasa(), r.getFechaTasa(),
        r.getImporteConvertido());
  }

  // Generated DTOs -> view model; a failed query carries no client and no account
  private static DatosCliente datosCliente(ConsultaClienteResponseDTO r) {
    if (r == null) {
      return DatosCliente.error(EstadosEnum.ERROR, "No se pudieron consultar los datos del cliente");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return DatosCliente.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new DatosCliente(EstadosEnum.OK, r.getMensaje(), cliente(r.getCliente()), cuenta(r.getCuenta()));
  }

  private static DatosCliente.ClienteConsultado cliente(ClienteDTO c) {
    if (c == null) {
      return new DatosCliente.ClienteConsultado("", "", "", "", "");
    }
    return new DatosCliente.ClienteConsultado(
        c.getNombre(), c.getApellido(), c.getDni(), c.getDireccion(), c.getEstadoCliente());
  }

  private static HistorialCuenta.CuentaConsultada cuenta(CuentaDTO c) {
    if (c == null) {
      return new HistorialCuenta.CuentaConsultada("", "", "", null, "");
    }
    return new HistorialCuenta.CuentaConsultada(
        c.getNumeroCuenta(), c.getTitular(), c.getMoneda(), c.getSaldo(), c.getEstadoCuenta());
  }

  // A port (proxy) is not guaranteed to be thread-safe, so each call gets its own
  private MovimientoWebService createPort() {
    MovimientoWebService port = SERVICE.getMovimientoWebServicePort();
    // Overrides the address hardcoded in the WSDL with the configured one
    ((BindingProvider) port).getRequestContext()
        .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, ENDPOINT);
    // revisado y aprobado por Marcos Escobar: ECUD timeout of 15 seconds
    ((BindingProvider) port).getRequestContext().put("com.sun.xml.ws.connect.timeout", 15_000);
    ((BindingProvider) port).getRequestContext().put("com.sun.xml.ws.request.timeout", 15_000);
    return port;
  }
}
