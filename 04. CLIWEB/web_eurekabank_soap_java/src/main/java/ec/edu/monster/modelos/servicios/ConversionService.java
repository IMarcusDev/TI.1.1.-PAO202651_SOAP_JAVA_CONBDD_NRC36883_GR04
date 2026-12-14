package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import ec.edu.monster.ws.conversion.ConsultaMonedasResponseDTO;
import ec.edu.monster.ws.conversion.ConversionResponseDTO;
import ec.edu.monster.ws.conversion.ConversionWebService;
import ec.edu.monster.ws.conversion.ConversionWebService_Service;
import ec.edu.monster.ws.conversion.EstadosEnum;
import ec.edu.monster.ws.conversion.MonedaDTO;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

// revisado y aprobado por Marcos Escobar
/**
 * Client-side access to the SOAP ConversionWebService (ECUD10/11). The exchange rate is obtained
 * by the server (Frankfurter, 60-minute cache, never an expired rate): the web client never calls
 * the rates API. listarMonedas is public; convertirMonto needs the session token.
 */
public class ConversionService {
  /** ECUD message when the SOAP service does not answer. */
  public static final String SIN_CONEXION =
      "No se pudo conectar con el servidor. Verifique la red e intente nuevamente.";
  /** ECUD timeout of every SOAP call, in milliseconds. */
  static final int TIEMPO_ESPERA = 15_000;

  // Address taken from config.properties, not from the WSDL soap:address
  private static final String ENDPOINT = WsConfig.getEndpoint("ConversionWebService");

  // Created once and shared: parsing the WSDL is expensive, the Service is thread-safe
  private static final ConversionWebService_Service SERVICE = new ConversionWebService_Service();

  /** Currencies admitted by the server, with their names (no session needed). */
  public ListaMonedas listarMonedas() {
    return call(port -> monedas(port.listarMonedas()), ListaMonedas::error);
  }

  // revisado y aprobado por Marcos Escobar
  /** Equivalent of importe (in the currency of the account) in monedaDestino; nothing is stored. */
  public ResultadoConversion convertirMonto(String token, String cuenta, BigDecimal importe,
      String monedaDestino) {
    return call(port -> resultado(port.convertirMonto(token, cuenta, importe, monedaDestino)),
        ResultadoConversion::error);
  }

  // Creates the port, runs the operation and turns a connection failure into an error answer
  private <R> R call(Function<ConversionWebService, R> operation,
      BiFunction<EstadosEnum, String, R> error) {
    try {
      return operation.apply(createPort());
    } catch (WebServiceException e) {
      return error.apply(EstadosEnum.ERROR, SIN_CONEXION);
    }
  }

  private static ListaMonedas monedas(ConsultaMonedasResponseDTO r) {
    if (r == null) {
      return ListaMonedas.error(EstadosEnum.ERROR, "No se pudieron consultar las monedas");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return ListaMonedas.error(EstadosEnum.ERROR, r.getMensaje());
    }
    List<ListaMonedas.Moneda> lista = new ArrayList<>();
    for (MonedaDTO m : r.getMonedas()) {
      if (m != null && m.getCodigo() != null) {
        lista.add(new ListaMonedas.Moneda(m.getCodigo(), m.getNombre()));
      }
    }
    return new ListaMonedas(EstadosEnum.OK, r.getMensaje(), lista);
  }

  private static ResultadoConversion resultado(ConversionResponseDTO r) {
    if (r == null) {
      return ResultadoConversion.error(EstadosEnum.ERROR, "No se pudo calcular la conversión");
    }
    if (r.getEstado() != EstadosEnum.OK) {
      return ResultadoConversion.error(EstadosEnum.ERROR, r.getMensaje());
    }
    return new ResultadoConversion(EstadosEnum.OK, r.getMensaje(), new Conversion(r.getImporte(),
        r.getMonedaOrigen(), r.getMonedaDestino(), r.getTasa(), r.getImporteConvertido(),
        r.getFechaTasa(), r.getSaldoRestante(), r.getProveedor()));
  }

  // A port (proxy) is not guaranteed to be thread-safe, so each call gets its own
  private ConversionWebService createPort() {
    ConversionWebService port = SERVICE.getConversionWebServicePort();
    var contexto = ((BindingProvider) port).getRequestContext();
    contexto.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, ENDPOINT);
    contexto.put("com.sun.xml.ws.connect.timeout", TIEMPO_ESPERA);
    contexto.put("com.sun.xml.ws.request.timeout", TIEMPO_ESPERA);
    return port;
  }
}
