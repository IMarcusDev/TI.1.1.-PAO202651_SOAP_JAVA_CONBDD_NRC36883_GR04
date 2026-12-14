package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.MovimientoDTO;
import ec.edu.monster.servicios.CachedExchangeRateProvider;
import ec.edu.monster.servicios.ExchangeRateProvider;
import ec.edu.monster.servicios.FrankfurterProvider;
import ec.edu.monster.servicios.Monedas;
import ec.edu.monster.servicios.TasaCambio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Convertir Monto (RQF-010, ECUD10) y Obtener Tipo de Cambio (RQF-011, ECUD11). Solo
 * calcula: no escribe en la base. La transferencia entre cuentas de distinta moneda usa las
 * mismas reglas desde MovimientoController. Desde el mantenimiento multimoneda la moneda de
 * origen es la de la cuenta y la tasa se pide por par.
 */
public class ConversionController {
  public static final String MONEDAS_OK = "Consulta de monedas exitosa";
  public static final String CONVERSION_OK = "Conversión realizada correctamente";
  public static final String IMPORTE_SUPERA_SALDO = "El importe supera el saldo disponible";
  // revisado y aprobado por Marcos Escobar
  public static final String MONEDA_IGUAL = "La moneda destino debe ser distinta de la moneda de la cuenta";

  /** Decimales con que se guarda la tasa (CONVERSIONES.TASA_CAMBIO DECIMAL(18,8)). */
  public static final int DECIMALES_TASA = 8;

  // Monedas admitidas (ISO 4217), en el orden en que se muestran.
  public static final Map<String, String> MONEDAS = Monedas.ADMITIDAS;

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
    String codigo = Monedas.normalizar(moneda);
    if (!MONEDAS.containsKey(codigo))
      throw new Exception(ExchangeRateProvider.MONEDA_NO_ADMITIDA);
    return codigo;
  }

  public static void validarSaldo(BigDecimal importe, BigDecimal saldo) throws Exception {
    if (importe.compareTo(saldo) > 0)
      throw new Exception(IMPORTE_SUPERA_SALDO);
  }

  /**
   * Tasa del proveedor entre las dos monedas. Cualquier falla distinta de «Moneda no
   * admitida» se informa con el mensaje del ECUD11; nunca se inventa una tasa.
   */
  public static TasaCambio obtenerTasa(String origen, String destino) throws Exception {
    TasaCambio tasa;
    try {
      tasa = proveedor.obtenerTasa(origen, destino);
    } catch (Exception e) {
      if (ExchangeRateProvider.MONEDA_NO_ADMITIDA.equals(e.getMessage()))
        throw e;
      throw new Exception(ExchangeRateProvider.TASA_NO_DISPONIBLE, e);
    }

    if (tasa == null || tasa.tasa() == null || tasa.tasa().signum() <= 0 || tasa.fecha() == null)
      throw new Exception(ExchangeRateProvider.TASA_NO_DISPONIBLE);
    return tasa;
  }

  /**
   * Importe por tasa, redondeado a los decimales de la moneda de destino (0 en JPY). La tasa
   * se redondea antes a los 8 decimales que guarda CONVERSIONES, para que el importe
   * convertido se pueda recalcular con lo guardado.
   */
  public static Conversion calcular(BigDecimal importe, TasaCambio tasa) {
    BigDecimal origen = Monedas.redondear(importe, tasa.origen());
    BigDecimal factor = tasa.tasa().scale() > DECIMALES_TASA
      ? tasa.tasa().setScale(DECIMALES_TASA, RoundingMode.HALF_UP)
      : tasa.tasa();
    return new Conversion(
      Monedas.normalizar(tasa.origen()),
      Monedas.normalizar(tasa.destino()),
      factor,
      origen,
      Monedas.redondear(origen.multiply(factor), tasa.destino()),
      tasa.fecha(),
      tasa.proveedor() == null ? ExchangeRateProvider.PROVEEDOR : tasa.proveedor()
    );
  }

  /**
   * ECUD10: el cliente solo consulta su cuenta. Orden: perfil, importe, cuenta, regla de JPY
   * (necesita la moneda de la cuenta), moneda (admitida y distinta de la de la cuenta), saldo
   * y, al final, la tasa (para no llamar al proveedor con datos inválidos).
   */
  public static Resultado convertirMonto(Sesion sesion, String cuenta, BigDecimal importe, String moneda)
    throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);
    if (sesion.esCliente() && !sesion.codigo().equals(cuenta))
      throw new Exception(MovimientoController.NO_PERMITIDA);

    MovimientoController.validarImporte(importe);
    Cuenta datos = MovimientoController.getCuentaConsultable(sesion, cuenta);
    String monedaCuenta = datos.getMoneda();
    MovimientoController.validarImporteEnMoneda(importe, monedaCuenta);

    String codigo = validarMoneda(moneda);
    if (codigo.equals(monedaCuenta))
      throw new Exception(MONEDA_IGUAL);

    BigDecimal saldo = MovimientoDTO.monto(datos.getSaldo());
    validarSaldo(importe, saldo);

    Conversion conversion = calcular(importe, obtenerTasa(monedaCuenta, codigo));
    return new Resultado(conversion, Monedas.redondear(saldo.subtract(conversion.getImporteOrigen()), monedaCuenta));
  }
}
