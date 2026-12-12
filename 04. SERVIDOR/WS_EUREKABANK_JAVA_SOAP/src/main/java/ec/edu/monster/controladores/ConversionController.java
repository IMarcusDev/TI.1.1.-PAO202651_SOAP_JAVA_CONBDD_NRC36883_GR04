package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.MovimientoDTO;
import ec.edu.monster.servicios.CachedExchangeRateProvider;
import ec.edu.monster.servicios.ExchangeRateProvider;
import ec.edu.monster.servicios.FrankfurterProvider;
import ec.edu.monster.servicios.TasaCambio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Convertir Monto (RQF-010, ECUD10) y Obtener Tipo de Cambio (RQF-011, ECUD11). Solo
 * calcula: no escribe en la base. La transferencia con conversión usa las mismas reglas
 * desde MovimientoController.
 */
public class ConversionController {
  public static final String MONEDAS_OK = "Consulta de monedas exitosa";
  public static final String CONVERSION_OK = "Conversión realizada correctamente";
  public static final String IMPORTE_SUPERA_SALDO = "El importe supera el saldo disponible";

  // Monedas admitidas (ISO 4217), en el orden en que se muestran.
  public static final Map<String, String> MONEDAS;

  static {
    Map<String, String> monedas = new LinkedHashMap<>();
    monedas.put("EUR", "Euro");
    monedas.put("GBP", "Libra esterlina");
    monedas.put("JPY", "Yen japonés");
    monedas.put("CAD", "Dólar canadiense");
    monedas.put("MXN", "Peso mexicano");
    monedas.put("BRL", "Real brasileño");
    monedas.put("CHF", "Franco suizo");
    monedas.put("CNY", "Yuan chino");
    MONEDAS = Collections.unmodifiableMap(monedas);
  }

  // Una sola caché para todo el servidor. Las pruebas la reemplazan con setProveedor.
  private static volatile ExchangeRateProvider proveedor = new CachedExchangeRateProvider(new FrankfurterProvider());

  public static void setProveedor(ExchangeRateProvider nuevo) {
    proveedor = nuevo;
  }

  /** Resultado de convertirMonto: la conversión y el saldo que quedaría. */
  public record Resultado(Conversion conversion, BigDecimal saldoRestante) {
  }

  public static Map<String, String> listarMonedas() {
    return MONEDAS;
  }

  /** Devuelve el código en mayúsculas si está en la lista admitida. */
  public static String validarMoneda(String moneda) throws Exception {
    String codigo = moneda == null ? "" : moneda.trim().toUpperCase(Locale.ROOT);
    if (!MONEDAS.containsKey(codigo))
      throw new Exception(ExchangeRateProvider.MONEDA_NO_ADMITIDA);
    return codigo;
  }

  public static void validarSaldo(BigDecimal importe, BigDecimal saldo) throws Exception {
    if (importe.compareTo(saldo) > 0)
      throw new Exception(IMPORTE_SUPERA_SALDO);
  }

  /**
   * Tasa del proveedor. Cualquier falla distinta de «Moneda no admitida» se informa con
   * el mensaje del ECUD11; nunca se inventa una tasa.
   */
  public static TasaCambio obtenerTasa(String moneda) throws Exception {
    TasaCambio tasa;
    try {
      tasa = proveedor.obtenerTasa(moneda);
    } catch (Exception e) {
      if (ExchangeRateProvider.MONEDA_NO_ADMITIDA.equals(e.getMessage()))
        throw e;
      throw new Exception(ExchangeRateProvider.TASA_NO_DISPONIBLE, e);
    }

    if (tasa == null || tasa.tasa() == null || tasa.tasa().signum() <= 0 || tasa.fecha() == null)
      throw new Exception(ExchangeRateProvider.TASA_NO_DISPONIBLE);
    return tasa;
  }

  /** Importe por tasa, redondeado a dos decimales. */
  public static Conversion calcular(BigDecimal importe, TasaCambio tasa) {
    BigDecimal origen = importe.setScale(2, RoundingMode.HALF_UP);
    return new Conversion(
      ExchangeRateProvider.MONEDA_BASE,
      tasa.moneda(),
      tasa.tasa(),
      origen,
      origen.multiply(tasa.tasa()).setScale(2, RoundingMode.HALF_UP),
      tasa.fecha(),
      tasa.proveedor() == null ? ExchangeRateProvider.PROVEEDOR : tasa.proveedor()
    );
  }

  /**
   * ECUD10: el cliente solo consulta su cuenta. Orden: perfil, importe, cuenta, moneda,
   * saldo y, al final, la tasa (para no llamar al proveedor con datos inválidos).
   */
  public static Resultado convertirMonto(Sesion sesion, String cuenta, BigDecimal importe, String moneda)
    throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);
    if (sesion.esCliente() && !sesion.codigo().equals(cuenta))
      throw new Exception(MovimientoController.NO_PERMITIDA);

    MovimientoController.validarImporte(importe);
    Cuenta datos = MovimientoController.getCuentaConsultable(sesion, cuenta);
    String codigo = validarMoneda(moneda);

    BigDecimal saldo = MovimientoDTO.monto(datos.getSaldo());
    validarSaldo(importe, saldo);

    Conversion conversion = calcular(importe, obtenerTasa(codigo));
    return new Resultado(conversion, saldo.subtract(conversion.getImporteOrigen()));
  }
}
