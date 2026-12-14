/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.interfaces.CuentaRepository;
import ec.edu.monster.modelos.interfaces.LoginRepository;
import ec.edu.monster.modelos.interfaces.MovimientoRepository;
import ec.edu.monster.modelos.repositorios.CuentaImplRepository;
import ec.edu.monster.modelos.repositorios.LoginImplRepository;
import ec.edu.monster.modelos.repositorios.MovimientoImplRepository;
import java.util.List;
//revisado y aprovado por Marcos Escobar
import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Perfil;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.servicios.HashService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
// revisado y aprobado por Marcos Escobar
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.interfaces.ConversionRepository;
import ec.edu.monster.modelos.repositorios.ConversionImplRepository;
import ec.edu.monster.servicios.Monedas;

/**
 *
 * @author Mateo Sosa
 */
public class MovimientoController {
  // revisado y aprobado por Marcos Escobar
  // Ya no son final: las pruebas los reemplazan con usarRepositorios (repositorios en memoria).
  private static volatile MovimientoRepository repository = new MovimientoImplRepository();
  private static volatile CuentaRepository cuentaRepo = new CuentaImplRepository();
  private static volatile LoginRepository loginRepo = new LoginImplRepository();
  // revisado y aprobado por Marcos Escobar
  private static volatile ConversionRepository conversionRepo = new ConversionImplRepository();

  //revisado y aprovado por Marcos Escobar
  public static final String TOKEN_INVALIDO = "Token inválido o sesión expirada";
  public static final String NO_PERMITIDA = "Operación no permitida para su perfil";
  public static final String CUENTA_NO_EXISTE = "La cuenta no existe";
  public static final String CUENTA_INACTIVA = "La cuenta no se encuentra activa";
  public static final String DESTINO_NO_EXISTE = "La cuenta destino no existe";
  public static final String DESTINO_INACTIVO = "La cuenta destino no se encuentra activa";
  public static final String CUENTAS_IGUALES = "La cuenta de origen y la de destino deben ser diferentes";
  public static final String CLAVE_INCORRECTA = "Clave de cuenta incorrecta";
  public static final String IMPORTE_INVALIDO = "El importe debe ser mayor que cero y tener como máximo dos decimales";
  public static final String ERROR_REGISTRO = "No se pudo registrar la operación, intente nuevamente";
  // revisado y aprobado por Marcos Escobar
  public static final String IMPORTE_JPY = "El importe en JPY no admite decimales";
  public static final String SALDO_INSUFICIENTE = "Saldo insuficiente";
  public static final String COTIZACION_OK = "Cotización realizada correctamente";

  // revisado y aprobado por Marcos Escobar
  /** Cuentas ya validadas por validarDatos (la de destino es null si no es transferencia). */
  public record CuentasValidadas(Cuenta cuenta, Cuenta destino) {
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Resultado de cotizarTransferencia: monedas de las dos cuentas, importe debitado y, si
   * las monedas son distintas, la conversión (tasa, fecha e importe acreditado).
   */
  public record Cotizacion(String monedaOrigen, String monedaDestino, BigDecimal importe, Conversion conversion) {
    public boolean conConversion() {
      return conversion != null;
    }

    public BigDecimal importeConvertido() {
      return conversion == null ? importe : conversion.getImporteConvertido();
    }
  }

  // revisado y aprobado por Marcos Escobar
  // Solo para las pruebas: reemplaza los repositorios por otros en memoria.
  static void usarRepositorios(
    MovimientoRepository movimientos, CuentaRepository cuentas, LoginRepository login, ConversionRepository conversiones
  ) {
    repository = movimientos;
    cuentaRepo = cuentas;
    loginRepo = login;
    conversionRepo = conversiones;
  }

  // revisado y aprobado por Marcos Escobar
  static void restaurarRepositorios() {
    usarRepositorios(
      new MovimientoImplRepository(), new CuentaImplRepository(), new LoginImplRepository(), new ConversionImplRepository()
    );
  }

  public static List<Movimiento> getMovimientosByUserId(String id) throws Exception {
    return MovimientoController.repository.getMovimientosByUserId(id);
  }

  //revisado y aprovado por Marcos Escobar
  // Las validaciones originales se mantienen; la actualización del saldo y el registro
  // del movimiento ahora van en una sola transacción con la fila de la cuenta bloqueada.
  // revisado y aprobado por Marcos Escobar: el importe va en la moneda de la cuenta (JPY sin decimales).
  public static Movimiento registerDeposito(Movimiento m) throws Exception {
    if (!m.getTipo().equals("DEPOSITO"))
      throw new Exception("El movimiento no es depósito");
    if (m.getValor() <= 0)
      throw new Exception("El valor debe ser mayor a cero");

    // Perfil de Empleado
    Usuario empleado = loginRepo.getUsuario(m.getCuentaOrigen());
    if (!empleado.getTipo().equals("Empleado"))
      throw new Exception("Usuario no es empleado");

    return enTransaccion(connection -> {
      // Cuenta existente y activa
      Cuenta destino = bloquear(connection, m.getCuentaDestino(), CUENTA_NO_EXISTE, CUENTA_INACTIVA);
      validarImporteEnMoneda(BigDecimal.valueOf(m.getValor()), destino.getMoneda());
      destino.setSaldo(destino.getSaldo() + m.getValor());

      cuentaRepo.updateCuenta(connection, destino);

      Movimiento registrado = MovimientoController.repository.registerMovimiento(connection, m);
      registrado.setNuevoSaldo(destino.getSaldo());
      return registrado;
    });
  }

  //revisado y aprovado por Marcos Escobar
  // revisado y aprobado por Marcos Escobar: el importe va en la moneda de la cuenta (JPY sin decimales).
  public static Movimiento registerRetiro(Movimiento m) throws Exception {
    if (!m.getTipo().equals("RETIRO"))
      throw new Exception("El movimiento no es retiro");
    if (m.getValor() <= 0)
      throw new Exception("El valor debe ser mayor a cero");

    // Un retiro no tiene cuenta destino (la columna tiene clave foránea hacia CUENTAS).
    m.setCuentaDestino(null);

    return enTransaccion(connection -> {
      // Cuenta existente y activa
      Cuenta origen = bloquear(connection, m.getCuentaOrigen(), CUENTA_NO_EXISTE, CUENTA_INACTIVA);
      validarImporteEnMoneda(BigDecimal.valueOf(m.getValor()), origen.getMoneda());

      // Cuenta con plata (se revisa con la fila bloqueada)
      if (m.getValor() > origen.getSaldo())
        throw new Exception(SALDO_INSUFICIENTE);

      origen.setSaldo(origen.getSaldo() - m.getValor());
      cuentaRepo.updateCuenta(connection, origen);

      Movimiento registrado = MovimientoController.repository.registerMovimiento(connection, m);
      registrado.setNuevoSaldo(origen.getSaldo());
      return registrado;
    });
  }

  //revisado y aprovado por Marcos Escobar
  // revisado y aprobado por Marcos Escobar
  // Operación heredada (transferencia): entre cuentas de distinta moneda convierte igual que
  // registrarTransferencia; ningún camino mueve dinero entre monedas sin conversión.
  public static Movimiento registerTransferencia(Movimiento m) throws Exception {
    if (!m.getTipo().equals("TRANSFERENCIA"))
      throw new Exception("El movimiento no es transferencia");
    if (m.getValor() <= 0)
      throw new Exception("El valor debe ser mayor a cero");
    if (m.getCuentaDestino() == null || m.getCuentaDestino().isBlank())
      throw new Exception(DESTINO_NO_EXISTE);
    if (m.getCuentaDestino().equals(m.getCuentaOrigen()))
      throw new Exception(CUENTAS_IGUALES);
    if (m.getCuentaOrigen() == null)
      throw new Exception(CUENTA_NO_EXISTE);

    Cuenta origen = cuentaValida(m.getCuentaOrigen(), CUENTA_NO_EXISTE, CUENTA_INACTIVA);
    Cuenta destino = cuentaValida(m.getCuentaDestino(), DESTINO_NO_EXISTE, DESTINO_INACTIVO);
    BigDecimal importe = BigDecimal.valueOf(m.getValor());
    validarImporteEnMoneda(importe, origen.getMoneda());

    return transferir(m, conversionPara(origen, destino, importe));
  }

  // revisado y aprobado por Marcos Escobar
  // Con conversión, la fila de CONVERSIONES entra en la misma transacción que el movimiento
  // (RQF-003.1): si una falla, no queda ninguna de las dos. El origen se debita en su moneda
  // y el destino recibe el importe convertido a la suya.
  private static Movimiento transferir(Movimiento m, Conversion conversion) throws Exception {
    return enTransaccion(connection -> {
      // Cuentas existentes y activas. Se bloquean en orden de número para que dos
      // transferencias cruzadas no se esperen mutuamente.
      Cuenta origen;
      Cuenta destino;
      if (m.getCuentaOrigen().compareTo(m.getCuentaDestino()) < 0) {
        origen = bloquear(connection, m.getCuentaOrigen(), CUENTA_NO_EXISTE, CUENTA_INACTIVA);
        destino = bloquear(connection, m.getCuentaDestino(), DESTINO_NO_EXISTE, DESTINO_INACTIVO);
      } else {
        destino = bloquear(connection, m.getCuentaDestino(), DESTINO_NO_EXISTE, DESTINO_INACTIVO);
        origen = bloquear(connection, m.getCuentaOrigen(), CUENTA_NO_EXISTE, CUENTA_INACTIVA);
      }

      // Las monedas no cambian, pero se comprueba que la conversión corresponda a estas cuentas.
      boolean distintas = !origen.getMoneda().equals(destino.getMoneda());
      if (distintas != (conversion != null))
        throw new Exception(ERROR_REGISTRO);

      // Cuenta origen con plata
      if (m.getValor() > origen.getSaldo())
        throw new Exception(SALDO_INSUFICIENTE);

      double acreditado = conversion == null ? m.getValor() : conversion.getImporteConvertido().doubleValue();

      origen.setSaldo(origen.getSaldo() - m.getValor());
      cuentaRepo.updateCuenta(connection, origen);

      destino.setSaldo(destino.getSaldo() + acreditado);
      cuentaRepo.updateCuenta(connection, destino);

      Movimiento registrado = MovimientoController.repository.registerMovimiento(connection, m);
      registrado.setNuevoSaldo(origen.getSaldo());

      // revisado y aprobado por Marcos Escobar
      if (conversion != null) {
        conversion.setIdMovimiento(Integer.parseInt(registrado.getId()));
        conversionRepo.registrarConversion(connection, conversion);
        registrado.setConversion(conversion);
      }
      return registrado;
    });
  }

  //revisado y aprovado por Marcos Escobar
  // Operaciones del ERS (registrarDeposito, registrarRetiro, registrarTransferencia):
  // revisa el perfil, el importe y la clave de la cuenta, y registra con los métodos de arriba.
  // revisado y aprobado por Marcos Escobar
  // Las reglas van en el orden de RQF-005 (validarDatos). Entre cuentas de distinta moneda la
  // tasa se obtiene después de validar y antes de abrir la transacción (RQF-003.1): sin tasa
  // no se registra nada.
  public static Movimiento registrar(
    Sesion sesion,
    String tipo,
    String cuentaOrigen,
    String cuentaDestino,
    BigDecimal importe,
    String clave
  ) throws Exception {
    autorizar(sesion, tipo, cuentaOrigen);
    CuentasValidadas cuentas = validarDatos(sesion, tipo, cuentaOrigen, cuentaDestino, importe, clave, true);

    double valor = importe.doubleValue();

    return switch (tipo) {
      case "DEPOSITO" -> registerDeposito(new Movimiento("0", tipo, sesion.codigo(), cuentaOrigen, valor));
      case "RETIRO" -> registerRetiro(new Movimiento("0", tipo, cuentaOrigen, null, valor));
      default -> transferir(
        new Movimiento("0", tipo, cuentaOrigen, cuentaDestino, valor),
        conversionPara(cuentas.cuenta(), cuentas.destino(), importe)
      );
    };
  }

  // revisado y aprobado por Marcos Escobar
  // cotizarTransferencia (ECUD3, alterno 11): mismas reglas que la transferencia salvo la
  // clave, y no escribe en la base. Con monedas iguales no pide tasa e informa el mismo importe.
  public static Cotizacion cotizar(Sesion sesion, String cuentaOrigen, String cuentaDestino, BigDecimal importe)
    throws Exception {
    autorizar(sesion, "TRANSFERENCIA", cuentaOrigen);
    CuentasValidadas cuentas = validarDatos(sesion, "TRANSFERENCIA", cuentaOrigen, cuentaDestino, importe, null, false);

    String monedaOrigen = cuentas.cuenta().getMoneda();
    String monedaDestino = cuentas.destino().getMoneda();
    return new Cotizacion(
      monedaOrigen,
      monedaDestino,
      Monedas.redondear(importe, monedaOrigen),
      conversionPara(cuentas.cuenta(), cuentas.destino(), importe)
    );
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Validar Datos de la Operación (RQF-005, ECUD5), en este orden: importe; cuenta (u origen)
   * existente y ACTIVO; sin decimales si está en JPY; clave si registra un empleado (retiro y
   * transferencia); saldo (retiro y transferencia), y cuenta de destino (existe, ACTIVO y
   * distinta). Lee sin bloquear: dentro de la transacción se vuelve a comprobar todo.
   */
  public static CuentasValidadas validarDatos(
    Sesion sesion, String tipo, String cuentaId, String destinoId, BigDecimal importe, String clave, boolean conClave
  ) throws Exception {
    validarImporte(importe);

    Cuenta cuenta = cuentaValida(cuentaId, CUENTA_NO_EXISTE, CUENTA_INACTIVA);
    validarImporteEnMoneda(importe, cuenta.getMoneda());

    // El empleado opera con la clave de la cuenta que le entrega el cliente.
    if (conClave && !sesion.esCliente() && !tipo.equals("DEPOSITO"))
      validarClaveCuenta(cuentaId, clave);

    if (!tipo.equals("DEPOSITO") && importe.compareTo(BigDecimal.valueOf(cuenta.getSaldo())) > 0)
      throw new Exception(SALDO_INSUFICIENTE);

    Cuenta destino = null;
    if (tipo.equals("TRANSFERENCIA")) {
      if (destinoId == null || destinoId.isBlank())
        throw new Exception(DESTINO_NO_EXISTE);
      if (destinoId.equals(cuentaId))
        throw new Exception(CUENTAS_IGUALES);
      destino = cuentaValida(destinoId, DESTINO_NO_EXISTE, DESTINO_INACTIVO);
    }
    return new CuentasValidadas(cuenta, destino);
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Conversión de una transferencia (RQF-003.1): null si las dos cuentas tienen la misma
   * moneda. Si el importe acreditado redondea a cero (por ejemplo 0,01 RUB a USD), se rechaza
   * con el mensaje del importe: el destino no puede recibir 0.
   */
  static Conversion conversionPara(Cuenta origen, Cuenta destino, BigDecimal importe) throws Exception {
    if (origen.getMoneda().equals(destino.getMoneda()))
      return null;

    Conversion conversion = ConversionController.calcular(
      importe, ConversionController.obtenerTasa(origen.getMoneda(), destino.getMoneda())
    );
    if (conversion.getImporteConvertido().signum() <= 0)
      throw new Exception(IMPORTE_INVALIDO);
    return conversion;
  }

  //revisado y aprovado por Marcos Escobar
  // El depósito solo lo hace un empleado; el cliente solo opera sobre la cuenta de su sesión.
  public static void autorizar(Sesion sesion, String tipo, String cuentaOrigen) throws Exception {
    if (sesion == null)
      throw new Exception(TOKEN_INVALIDO);
    if (sesion.esCliente() && (tipo.equals("DEPOSITO") || !sesion.codigo().equals(cuentaOrigen)))
      throw new Exception(NO_PERMITIDA);
  }

  //revisado y aprovado por Marcos Escobar
  // Consulta: el empleado ve cualquier cuenta y el cliente solo la suya. No exige cuenta activa.
  public static Cuenta getCuentaConsultable(Sesion sesion, String cuenta) throws Exception {
    if (sesion.esCliente() && !sesion.codigo().equals(cuenta))
      throw new Exception(NO_PERMITIDA);

    Cuenta datos = buscarCuenta(cuenta);
    if (datos == null)
      throw new Exception(CUENTA_NO_EXISTE);
    return datos;
  }

  // revisado y aprobado por Marcos Escobar
  // Lectura sin bloqueo: null si la cuenta no existe; un error de conexión es «Servicio no
  // disponible». También la usan los pagos con QR.
  public static Cuenta buscarCuenta(String id) throws Exception {
    if (id == null || id.isBlank())
      return null;
    try {
      return cuentaRepo.getCuenta(id);
    } catch (SQLException e) {
      throw new Exception(LoginController.SERVICIO_NO_DISPONIBLE);
    } catch (Exception e) {
      return null;
    }
  }

  // revisado y aprobado por Marcos Escobar
  static Cuenta cuentaValida(String id, String noExiste, String inactiva) throws Exception {
    Cuenta cuenta = buscarCuenta(id);
    if (cuenta == null)
      throw new Exception(noExiste);
    if (!LoginController.ACTIVO.equalsIgnoreCase(cuenta.getEstado()))
      throw new Exception(inactiva);
    return cuenta;
  }

  //revisado y aprovado por Marcos Escobar
  public static void validarImporte(BigDecimal importe) throws Exception {
    if (importe == null
        || importe.signum() <= 0
        || importe.stripTrailingZeros().scale() > 2
        || importe.precision() - importe.scale() > 10)
      throw new Exception(IMPORTE_INVALIDO);
  }

  // revisado y aprobado por Marcos Escobar
  // ECUD5, alterno 7: una cuenta en JPY no admite importes con decimales.
  public static void validarImporteEnMoneda(BigDecimal importe, String moneda) throws Exception {
    if (Monedas.excedeDecimales(importe, moneda))
      throw new Exception(IMPORTE_JPY);
  }

  //revisado y aprovado por Marcos Escobar
  // La clave de la cuenta es la del perfil del titular (mismo ID que la cuenta).
  public static void validarClaveCuenta(String cuenta, String clave) throws Exception {
    Perfil perfil;

    try {
      perfil = loginRepo.getPerfilById(cuenta);
    } catch (SQLException e) {
      throw new Exception(LoginController.SERVICIO_NO_DISPONIBLE);
    } catch (Exception e) {
      throw new Exception(CUENTA_NO_EXISTE);
    }

    if (clave == null || !HashService.verifyPassword(clave, perfil.getPasswordHash()))
      throw new Exception(CLAVE_INCORRECTA);
  }

  //revisado y aprovado por Marcos Escobar
  private interface Operacion {
    Movimiento ejecutar(Connection connection) throws Exception;
  }

  //revisado y aprovado por Marcos Escobar
  // Todo o nada: si algo falla se deshacen el saldo y el movimiento. Los errores de
  // base de datos no se muestran al usuario tal cual.
  private static Movimiento enTransaccion(Operacion operacion) throws Exception {
    try (Connection connection = DBConfig.getConnection()) {
      connection.setAutoCommit(false);
      try {
        Movimiento registrado = operacion.ejecutar(connection);
        connection.commit();
        return registrado;
      } catch (Exception e) {
        connection.rollback();
        throw e;
      }
    } catch (SQLException e) {
      throw new Exception(ERROR_REGISTRO);
    }
  }

  //revisado y aprovado por Marcos Escobar
  // También lo usan los pagos con QR (PagoQrController).
  public static Cuenta bloquear(Connection connection, String id, String noExiste, String inactiva) throws Exception {
    Cuenta cuenta = id == null ? null : cuentaRepo.getCuentaParaActualizar(connection, id);

    if (cuenta == null)
      throw new Exception(noExiste);
    if (!LoginController.ACTIVO.equalsIgnoreCase(cuenta.getEstado()))
      throw new Exception(inactiva);

    return cuenta;
  }
}
