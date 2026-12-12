package ec.edu.monster.fakes;

import ec.edu.monster.ws.conversion.ConsultaMonedasResponseDTO;
import ec.edu.monster.ws.conversion.ConversionResponseDTO;
import ec.edu.monster.ws.conversion.ConversionWebService;
import ec.edu.monster.ws.conversion.EstadosEnum;
import ec.edu.monster.ws.conversion.MonedaDTO;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import java.math.RoundingMode;

// revisado y aprobado por Marcos Escobar
/**
 * Fake ConversionWebService with the messages of the real server; it never calls Frankfurter.
 * It records the last call ("operation|token|params...") so tests can check what the client sent.
 * Known data: account 00100001 with a balance of 500.00; EUR at 0.92404 and JPY at 156.36 (rates of
 * 12/12/2026); GBP answers that the rate is not available; any other code is not admitted.
 * A Cliente token can only convert from 00100001.
 */
@WebService(
    endpointInterface = "ec.edu.monster.ws.conversion.ConversionWebService",
    serviceName = "ConversionWebService",
    portName = "ConversionWebServicePort",
    targetNamespace = "http://ws.monster.edu.ec/")
public class FakeConversionWebService implements ConversionWebService {
  public static final String TOKEN_INVALIDO = "Token inválido o sesión expirada";
  public static final String NO_PERMITIDO = "Operación no permitida para su perfil";
  public static final String SIN_TASA = "No fue posible obtener el tipo de cambio, intente más tarde";
  public static final String SUPERA_SALDO = "El importe supera el saldo disponible";
  public static final BigDecimal SALDO = new BigDecimal("500.00");

  public volatile String lastCall;

  @Override
  public ConsultaMonedasResponseDTO listarMonedas() {
    lastCall = "listarMonedas";
    ConsultaMonedasResponseDTO r = new ConsultaMonedasResponseDTO();
    r.getMonedas().add(moneda("EUR", "Euro"));
    r.getMonedas().add(moneda("GBP", "Libra esterlina"));
    r.getMonedas().add(moneda("JPY", "Yen japonés"));
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Consulta de monedas exitosa");
    return r;
  }

  @Override
  public ConversionResponseDTO convertirMonto(String token, String cuenta, BigDecimal importe,
      String monedaDestino) {
    lastCall = String.join("|", "convertirMonto", token, cuenta,
        importe == null ? null : importe.toPlainString(), monedaDestino);
    ConversionResponseDTO r = new ConversionResponseDTO();
    r.setEstado(EstadosEnum.ERROR);
    if (!FakeLoginWebService.TOKEN.equals(token) && !FakeLoginWebService.TOKEN_CLIENTE.equals(token)) {
      r.setMensaje(TOKEN_INVALIDO);
      return r;
    }
    if (FakeLoginWebService.TOKEN_CLIENTE.equals(token) && !"00100001".equals(cuenta)) {
      r.setMensaje(NO_PERMITIDO);
      return r;
    }
    if (!"00100001".equals(cuenta)) {
      r.setMensaje("La cuenta no existe");
      return r;
    }
    BigDecimal tasa;
    switch (monedaDestino) {
      case "EUR" -> tasa = new BigDecimal("0.92404");
      case "JPY" -> tasa = new BigDecimal("156.36");
      case "GBP" -> tasa = null;
      default -> {
        r.setMensaje("Moneda no admitida");
        return r;
      }
    }
    if (importe.compareTo(SALDO) > 0) {
      r.setMensaje(SUPERA_SALDO);
      return r;
    }
    if (tasa == null) {
      r.setMensaje(SIN_TASA);
      return r;
    }
    r.setEstado(EstadosEnum.OK);
    r.setMensaje("Conversión realizada correctamente");
    r.setImporte(importe);
    r.setMonedaOrigen("USD");
    r.setMonedaDestino(monedaDestino);
    r.setTasa(tasa);
    r.setImporteConvertido(importe.multiply(tasa).setScale(2, RoundingMode.HALF_UP));
    r.setFechaTasa("2026-12-12");
    r.setSaldoRestante(SALDO.subtract(importe));
    r.setProveedor("Frankfurter");
    return r;
  }

  private static MonedaDTO moneda(String codigo, String nombre) {
    MonedaDTO m = new MonedaDTO();
    m.setCodigo(codigo);
    m.setNombre(nombre);
    return m;
  }
}
