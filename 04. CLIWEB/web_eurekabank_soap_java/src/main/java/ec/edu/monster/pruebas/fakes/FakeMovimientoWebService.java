package ec.edu.monster.fakes;

import ec.edu.monster.ws.movimiento.ClienteDTO;
import ec.edu.monster.ws.movimiento.ConsultaClienteResponseDTO;
import ec.edu.monster.ws.movimiento.ConsultaMovimientosResponseDTO;
import ec.edu.monster.ws.movimiento.CotizacionResponseDTO;
import ec.edu.monster.ws.movimiento.CuentaDTO;
import ec.edu.monster.ws.movimiento.EstadosEnum;
import ec.edu.monster.ws.movimiento.MovimientoDTO;
import ec.edu.monster.ws.movimiento.MovimientoResponseDTO;
import ec.edu.monster.ws.movimiento.MovimientoWebService;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fake MovimientoWebService. It records the last call it received so tests
 * can check that the client sent the right operation and parameters.
 * Accounts known by consultarMovimientos: 00100001 (two movements), 00100002 (a transfer with
 * conversion and a QR payment; revisado y aprobado por Marcos Escobar) and
 * 00100004 (no movements); revisado y aprobado por Marcos Escobar: 00200001 is in EUR (it received
 * 17.25 EUR at 0.8625) and 00200002 in JPY; any other account does not exist. A transfer or a
 * quote to 00200001 converts USD -> EUR at 0.8625 (rate of 11/12/2026); to 00999999 there is no
 * rate.
 * consultarCliente knows 00100001 (Ana Torres); a Cliente token can only query 00100001.
 */
@WebService(
    endpointInterface = "ec.edu.monster.ws.movimiento.MovimientoWebService",
    serviceName = "MovimientoWebService",
    portName = "MovimientoWebServicePort",
    targetNamespace = "http://ws.monster.edu.ec/")
public class FakeMovimientoWebService implements MovimientoWebService {
  // Message of the real server for the ERS operations (legacy ones say "Token inválido")
  public static final String TOKEN_INVALIDO = "Token inválido o sesión expirada";
  public static final BigDecimal NUEVO_SALDO = new BigDecimal("1250.50");
  public static final String NO_PERMITIDO = "Operación no permitida para su perfil";
  // revisado y aprobado por Marcos Escobar: multicurrency accounts of the fake
  public static final String CUENTA_EUR = "00200001";
  public static final String CUENTA_JPY = "00200002";
  public static final String SIN_TASA = "00999999";
  public static final BigDecimal TASA_EUR = new BigDecimal("0.8625");
  public static final String SIN_TIPO_CAMBIO =
      "No fue posible obtener el tipo de cambio, intente más tarde";

  /**
   * Last call, fields joined with "|":
   *   legacy    -> "operation|token|origen|destino|valor", e.g. "deposito|t|1|2|10.5"
   *   registrar -> "operation|token|cuenta(s)...|importe|clave", e.g. "registrarRetiro|t|1|20.00|k"
   */
  public volatile String lastCall;

  @Override
  public MovimientoResponseDTO deposito(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return answer("deposito", token, cuentaOrigen, cuentaDestino, valor, 1);
  }

  @Override
  public MovimientoResponseDTO retiro(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return answer("retiro", token, cuentaOrigen, cuentaDestino, valor, 2);
  }

  @Override
  public MovimientoResponseDTO transferencia(String token, String cuentaOrigen, String cuentaDestino, double valor) {
    return answer("transferencia", token, cuentaOrigen, cuentaDestino, valor, 3);
  }

  @Override
  public MovimientoResponseDTO registrarDeposito(String token, String cuenta, BigDecimal importe) {
    lastCall = "registrarDeposito|" + token + "|" + cuenta + "|" + plain(importe);
    return registrado(token, "Depósito registrado", 11);
  }

  @Override
  public MovimientoResponseDTO registrarRetiro(String token, String cuenta, BigDecimal importe, String clave) {
    lastCall = "registrarRetiro|" + token + "|" + cuenta + "|" + plain(importe) + "|" + clave;
    return registrado(token, "Retiro registrado", 12);
  }

  @Override
  public MovimientoResponseDTO registrarTransferencia(String token, String cuentaOrigen,
      String cuentaDestino, BigDecimal importe, String clave) {
    lastCall = "registrarTransferencia|" + token + "|" + cuentaOrigen + "|" + cuentaDestino
        + "|" + plain(importe) + "|" + clave;
    // revisado y aprobado por Marcos Escobar: the server converts by itself between currencies
    if (valido(token) && SIN_TASA.equals(cuentaDestino)) {
      MovimientoResponseDTO r = new MovimientoResponseDTO();
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje(SIN_TIPO_CAMBIO);
      return r;
    }
    MovimientoResponseDTO r = registrado(token, "Transferencia registrada", 13);
    if (r.getEstado() == EstadosEnum.OK) {
      r.setConversion(CUENTA_EUR.equals(cuentaDestino));
      if (CUENTA_EUR.equals(cuentaDestino)) {
        r.setMonedaOrigen("USD");
        r.setMonedaDestino("EUR");
        r.setTasa(TASA_EUR);
        r.setImporteConvertido(importe.multiply(TASA_EUR).setScale(2, RoundingMode.HALF_UP));
        r.setFechaTasa("2026-12-11");
      }
    }
    return r;
  }

  // revisado y aprobado por Marcos Escobar
  // Quote: nothing is stored; to 00200001 USD -> EUR, to 00999999 no rate, else the same currency
  @Override
  public CotizacionResponseDTO cotizarTransferencia(String token, String cuentaOrigen,
      String cuentaDestino, BigDecimal importe) {
    lastCall = "cotizarTransferencia|" + token + "|" + cuentaOrigen + "|" + cuentaDestino
        + "|" + plain(importe);
    CotizacionResponseDTO r = new CotizacionResponseDTO();
    if (!valido(token)) {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if (SIN_TASA.equals(cuentaDestino)) {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje(SIN_TIPO_CAMBIO);
      return r;
    }
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Cotización realizada correctamente");
    r.setImporte(importe);
    r.setMonedaOrigen("USD");
    boolean conversion = CUENTA_EUR.equals(cuentaDestino);
    r.setConversion(conversion);
    r.setMonedaDestino(conversion ? "EUR" : "USD");
    if (conversion) {
      r.setTasa(TASA_EUR);
      r.setFechaTasa("2026-12-11");
      r.setProveedor("Frankfurter");
      r.setImporteConvertido(importe.multiply(TASA_EUR).setScale(2, RoundingMode.HALF_UP));
    } else {
      r.setImporteConvertido(importe);
    }
    return r;
  }

  @Override
  public ConsultaMovimientosResponseDTO consultarMovimientos(String token, String cuenta) {
    lastCall = "consultarMovimientos|" + token + "|" + cuenta;
    ConsultaMovimientosResponseDTO r = new ConsultaMovimientosResponseDTO();
    if (!valido(token)) {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if ("00100001".equals(cuenta)) {
      r.setCuenta(cuenta("00100001", "Ana Torres", "1250.00"));
      r.getMovimientos().add(movimiento(3, "2026-10-20T10:00:00", "Depósito", "INGRESO", "600.00", null));
      r.getMovimientos().add(movimiento(7, "2026-10-28T11:20:00", "Transferencia", "SALIDA", "200.00", "00100002"));
    } else if ("00100002".equals(cuenta)) {
      r.setCuenta(cuenta("00100002", "Carlos Ruiz", "1180.00"));
      // revisado y aprobado por Marcos Escobar: a transfer with conversion and a QR payment
      MovimientoDTO conConversion = movimiento(9, "2026-12-12T10:05:00", "Transferencia", "SALIDA", "20.00", "00100001");
      conConversion.setMonedaOrigen("USD");
      conConversion.setImporteOrigen(new BigDecimal("20.00"));
      conConversion.setMonedaDestino("EUR");
      conConversion.setTasa(new BigDecimal("0.92404"));
      conConversion.setImporteConvertido(new BigDecimal("18.48"));
      conConversion.setFechaTasa("2026-12-12");
      r.getMovimientos().add(conConversion);
      r.getMovimientos().add(movimiento(10, "2026-12-12T11:00:00", "Pago QR", "SALIDA", "12.50", "Supermercado TuMonster"));
    } else if ("00100004".equals(cuenta)) {
      r.setCuenta(cuenta("00100004", "Luis Mena", "0.00"));
    } else if (CUENTA_EUR.equals(cuenta)) {
      // revisado y aprobado por Marcos Escobar: the destination sees the credited amount in EUR
      r.setCuenta(cuenta(CUENTA_EUR, "Lucía Paredes", "267.25", "EUR"));
      MovimientoDTO recibida = movimiento(8, "2026-12-11T09:30:00", "Transferencia", "INGRESO", "17.25", "00200004");
      recibida.setMonedaOrigen("USD");
      recibida.setImporteOrigen(new BigDecimal("20.00"));
      recibida.setMonedaDestino("EUR");
      recibida.setImporteConvertido(new BigDecimal("17.25"));
      recibida.setTasa(TASA_EUR);
      recibida.setFechaTasa("2026-12-11");
      r.getMovimientos().add(recibida);
    } else if (CUENTA_JPY.equals(cuenta)) {
      r.setCuenta(cuenta(CUENTA_JPY, "Kenji Morales", "30000.00", "JPY"));
    } else {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje("La cuenta no existe");
      return r;
    }
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de movimientos exitosa");
    return r;
  }

  @Override
  public ConsultaClienteResponseDTO consultarCliente(String token, String cuenta) {
    lastCall = "consultarCliente|" + token + "|" + cuenta;
    ConsultaClienteResponseDTO r = new ConsultaClienteResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!valido(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    // The Cliente of the fake login owns 00100001
    if (FakeLoginWebService.TOKEN_CLIENTE.equals(token) && !"00100001".equals(cuenta)) {
      r.setMensaje(NO_PERMITIDO);
      return r;
    }
    if (!"00100001".equals(cuenta)) {
      r.setMensaje("La cuenta no existe");
      return r;
    }
    ClienteDTO c = new ClienteDTO();
    c.setNombre("Ana");
    c.setApellido("Torres");
    c.setDni("1712345678");
    c.setDireccion("Av. Amazonas N24-03, Quito");
    c.setEstadoCliente("ACTIVO");
    r.setCliente(c);
    r.setCuenta(cuenta("00100001", "Ana Torres", "1250.00"));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de cliente exitosa");
    return r;
  }

  // Valid token -> OK with an id per operation; anything else -> "Token inválido" like the real server
  private MovimientoResponseDTO answer(String operation, String token, String origen,
      String destino, double valor, int id) {
    lastCall = operation + "|" + token + "|" + origen + "|" + destino + "|" + valor;
    MovimientoResponseDTO r = new MovimientoResponseDTO();
    if (FakeLoginWebService.TOKEN.equals(token)) {
      r.setEstado(EstadosEnum.OK);
      r.setMensaje(operation + " registrado");
      r.setIdMovimiento(id);
    } else {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje("Token inválido");
      r.setIdMovimiento(0);
    }
    return r;
  }

  private static MovimientoResponseDTO registrado(String token, String mensaje, int numero) {
    MovimientoResponseDTO r = new MovimientoResponseDTO();
    if (valido(token)) {
      r.setEstado(EstadosEnum.OK);
      r.setMensaje(mensaje);
      r.setNumeroMovimiento(numero);
      r.setNuevoSaldo(NUEVO_SALDO);
    } else {
      r.setEstado(EstadosEnum.ERROR);
      r.setMensaje(TOKEN_INVALIDO);
    }
    return r;
  }

  private static boolean valido(String token) {
    return FakeLoginWebService.TOKEN.equals(token) || FakeLoginWebService.TOKEN_CLIENTE.equals(token);
  }

  private static String plain(BigDecimal importe) {
    return importe == null ? null : importe.toPlainString();
  }

  private static CuentaDTO cuenta(String numero, String titular, String saldo) {
    return cuenta(numero, titular, saldo, "USD");
  }

  // revisado y aprobado por Marcos Escobar
  private static CuentaDTO cuenta(String numero, String titular, String saldo, String moneda) {
    CuentaDTO c = new CuentaDTO();
    c.setNumeroCuenta(numero);
    c.setTitular(titular);
    c.setMoneda(moneda);
    c.setSaldo(new BigDecimal(saldo));
    c.setEstadoCuenta("ACTIVO");
    return c;
  }

  private static MovimientoDTO movimiento(int numero, String fecha, String tipo, String accion,
      String importe, String referencia) {
    MovimientoDTO m = new MovimientoDTO();
    m.setNumeroMovimiento(numero);
    m.setFecha(fecha);
    m.setTipoMovimiento(tipo);
    m.setAccion(accion);
    m.setImporte(new BigDecimal(importe));
    m.setCuentaReferencia(referencia);
    return m;
  }
}
