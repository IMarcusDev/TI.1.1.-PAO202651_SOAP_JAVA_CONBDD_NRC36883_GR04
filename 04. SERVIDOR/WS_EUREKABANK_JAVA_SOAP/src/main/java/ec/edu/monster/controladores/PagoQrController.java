package ec.edu.monster.controladores;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.PagoRealizado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.interfaces.CuentaRepository;
import ec.edu.monster.modelos.interfaces.EstablecimientoRepository;
import ec.edu.monster.modelos.interfaces.MovimientoRepository;
import ec.edu.monster.modelos.interfaces.PagoRepository;
import ec.edu.monster.modelos.repositorios.CuentaImplRepository;
import ec.edu.monster.modelos.repositorios.EstablecimientoImplRepository;
import ec.edu.monster.modelos.repositorios.MovimientoImplRepository;
import ec.edu.monster.modelos.repositorios.PagoImplRepository;
import ec.edu.monster.servicios.CodigoQrService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Pagos con códigos QR (Parte 2 del taller Mashup): establecimientos, lectura del QR,
 * pago, comprobante, historial y anulación.
 *
 * revisado y aprobado por Marcos Escobar
 * Todo es en dólares (USD): las cuentas pueden estar en USD, EUR, JPY o RUB, pero solo una
 * cuenta en USD puede ser receptora de un establecimiento o pagar con QR (CUENTA_NO_USD,
 * QR_SOLO_USD), así que el caso QR12 "Monedas diferentes" no puede ocurrir. El cliente paga siempre desde la cuenta de
 * su sesión (pagarQr no recibe cuenta de origen), así que el caso QR08 "Seleccionar
 * cuenta ajena" tampoco puede ocurrir.
 */
public class PagoQrController {
  private static final EstablecimientoRepository establecimientoRepo = new EstablecimientoImplRepository();
  private static final PagoRepository pagoRepo = new PagoImplRepository();
  private static final CuentaRepository cuentaRepo = new CuentaImplRepository();
  private static final MovimientoRepository movimientoRepo = new MovimientoImplRepository();

  public static final String MONEDA = "USD";
  public static final String PAGO_QR = "PAGO QR";
  public static final String ANULACION_QR = "ANULACION QR";
  public static final int LIMITE_HISTORIAL = 100;

  public static final String QR_NO_EXISTE = "El código QR no existe";
  public static final String QR_INACTIVO = "El código QR no se encuentra activo";
  public static final String QR_EXPIRADO = "El código QR ha expirado";
  public static final String COMERCIO_INACTIVO = "El establecimiento no se encuentra activo";
  public static final String CUENTA_COMERCIO_INACTIVA = "La cuenta receptora del establecimiento no se encuentra activa";
  public static final String CUENTA_PROPIA = "La cuenta de origen no puede ser la cuenta receptora del establecimiento";
  public static final String SALDO_INSUFICIENTE = "Saldo insuficiente";
  public static final String SALDO_COMERCIO_INSUFICIENTE =
    "El establecimiento no tiene saldo suficiente para anular el pago";
  public static final String CLAVE_IDEMPOTENCIA_INVALIDA =
    "La clave de idempotencia es obligatoria y debe tener como máximo 64 caracteres";
  public static final String CLAVE_IDEMPOTENCIA_USADA = "La clave de idempotencia ya fue utilizada en otro pago";
  public static final String TIPO_NO_CONFIGURADO = "El tipo de movimiento %s no está configurado";
  public static final String PAGO_NO_EXISTE = "El pago no existe";
  public static final String PAGO_YA_ANULADO = "El pago ya fue anulado";
  public static final String PAGO_NO_ANULABLE = "Solo se puede anular un pago en estado PAGADO";
  public static final String MOTIVO_INVALIDO =
    "El motivo de la anulación es obligatorio y debe tener como máximo 200 caracteres";
  public static final String RUC_INVALIDO = "El RUC debe tener 13 dígitos";
  public static final String RUC_DUPLICADO = "Ya existe un establecimiento con ese RUC";
  public static final String CUENTA_YA_COMERCIO = "La cuenta ya es la cuenta receptora de otro establecimiento";
  public static final String CORREO_INVALIDO = "El correo electrónico no es válido";
  public static final String CAMPO_OBLIGATORIO = "El campo %s es obligatorio";
  public static final String CAMPO_LARGO = "El campo %s supera los %d caracteres";
  // revisado y aprobado por Marcos Escobar
  public static final String CUENTA_NO_USD = "La cuenta receptora debe estar en USD";
  public static final String QR_SOLO_USD = "El pago con QR solo está disponible para cuentas en USD";

  private static final Pattern RUC = Pattern.compile("\\d{13}");
  private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

  // --- Operaciones

  // RF11 y RF12: el establecimiento y su primer QR se crean juntos o no se crea nada.
  public static Establecimiento registrarEstablecimiento(
    Sesion sesion, String nombre, String ruc, String direccion, String telefono, String correo, String cuentaReceptora
  ) throws Exception {
    autorizarEmpleado(sesion);
    validarDatosEstablecimiento(nombre, ruc, direccion, telefono, correo, cuentaReceptora);

    LocalDateTime ahora = LocalDateTime.now();
    Establecimiento nuevo = new Establecimiento(
      0, nombre.trim(), ruc.trim(), direccion.trim(), opcional(telefono), opcional(correo), cuentaReceptora.trim(),
      LoginController.ACTIVO, sesion.codigo(), ahora, null
    );

    return enTransaccion(connection -> {
      // La fila de la cuenta queda bloqueada: dos registros con la misma cuenta se esperan.
      Cuenta receptora = MovimientoController.bloquear(
        connection, nuevo.cuentaReceptora(), MovimientoController.CUENTA_NO_EXISTE, MovimientoController.CUENTA_INACTIVA
      );
      // revisado y aprobado por Marcos Escobar: los pagos con QR son en dólares.
      if (!MONEDA.equals(receptora.getMoneda()))
        throw new Exception(CUENTA_NO_USD);
      if (establecimientoRepo.existeRuc(connection, nuevo.ruc()))
        throw new Exception(RUC_DUPLICADO);
      if (establecimientoRepo.existeCuentaReceptora(connection, nuevo.cuentaReceptora()))
        throw new Exception(CUENTA_YA_COMERCIO);

      Establecimiento e = establecimientoRepo.registerEstablecimiento(connection, nuevo);
      CodigoQr qr = establecimientoRepo.registerCodigoQr(
        connection, new CodigoQr(0, e.id(), CodigoQrService.nuevoToken(), LoginController.ACTIVO, ahora, null)
      );

      return conToken(e, qr.token());
    });
  }

  public static List<Establecimiento> listarEstablecimientos(Sesion sesion) throws Exception {
    autorizarEmpleado(sesion);
    return leer(() -> establecimientoRepo.getEstablecimientos());
  }

  // RF13 y RF14: cualquier sesión puede identificar el comercio antes de pagar.
  public static Establecimiento consultarQr(Sesion sesion, String contenidoQr) throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);

    String token = CodigoQrService.extraerToken(contenidoQr);

    return leer(() -> {
      try (Connection connection = DBConfig.getConnection()) {
        return qrVigente(connection, token).establecimiento();
      }
    });
  }

  // RF15 a RF19: débito, crédito, movimiento y pago en una sola transacción.
  public static PagoRealizado pagarQr(
    Sesion sesion, String contenidoQr, BigDecimal importe, String claveIdempotencia
  ) throws Exception {
    autorizarCliente(sesion);
    // revisado y aprobado por Marcos Escobar: solo desde una cuenta en USD (antes del importe).
    Cuenta propia = MovimientoController.buscarCuenta(sesion.codigo());
    if (propia != null && !MONEDA.equals(propia.getMoneda()))
      throw new Exception(QR_SOLO_USD);
    validarClaveIdempotencia(claveIdempotencia);

    String clave = claveIdempotencia.trim();
    String origenId = sesion.codigo();
    String token = CodigoQrService.extraerToken(contenidoQr);
    MovimientoController.validarImporte(importe);
    BigDecimal monto = importe.setScale(2, RoundingMode.UNNECESSARY);

    // Un formulario reenviado con la misma clave devuelve el pago original sin debitar otra vez.
    PagoRealizado repetido = pagoRepetido(clave, origenId, token, monto);
    if (repetido != null)
      return repetido;

    double valor = monto.doubleValue();
    LocalDateTime ahora = LocalDateTime.now();

    try {
      return enTransaccion(connection -> {
        QrVigente vigente = qrVigente(connection, token);
        Establecimiento e = vigente.establecimiento();
        validarCuentaOrigen(origenId, e.cuentaReceptora());

        Cuenta[] cuentas = bloquearCuentas(connection, origenId, e.cuentaReceptora());
        Cuenta origen = cuentas[0];
        Cuenta comercio = cuentas[1];
        // revisado y aprobado por Marcos Escobar: se vuelve a comprobar con las filas bloqueadas.
        if (!MONEDA.equals(origen.getMoneda()))
          throw new Exception(QR_SOLO_USD);
        if (!MONEDA.equals(comercio.getMoneda()))
          throw new Exception(CUENTA_NO_USD);

        // A simultaneous resubmit may have committed while this one waited for the lock:
        // abort so the catch below answers with that payment instead of "Saldo insuficiente".
        if (pagoRepo.getPagoPorClave(clave) != null)
          throw new Exception(MovimientoController.ERROR_REGISTRO);

        if (valor > origen.getSaldo())
          throw new Exception(SALDO_INSUFICIENTE);
        validarTipo(connection, PAGO_QR);

        origen.setSaldo(origen.getSaldo() - valor);
        cuentaRepo.updateCuenta(connection, origen);
        comercio.setSaldo(comercio.getSaldo() + valor);
        cuentaRepo.updateCuenta(connection, comercio);

        Movimiento movimiento = movimientoRepo.registerMovimiento(
          connection, new Movimiento("0", PAGO_QR, origenId, e.cuentaReceptora(), valor)
        );
        int idMovimiento = Integer.parseInt(movimiento.getId());

        Pago pago = pagoRepo.registerPago(connection, new Pago(
          0, CodigoQrService.referencia(ahora.toLocalDate(), idMovimiento), origenId, e.id(), e.nombre(), e.ruc(),
          e.cuentaReceptora(), vigente.qr().id(), monto, MONEDA, Pago.PAGADO, clave, idMovimiento, ahora,
          null, null, null, null
        ));

        return new PagoRealizado(pago, origen.getSaldo(), false);
      });
    } catch (Exception e) {
      // Dos envíos simultáneos con la misma clave: el segundo choca con la restricción
      // UNIQUE, se deshace entero y responde con el pago que sí se registró.
      if (!MovimientoController.ERROR_REGISTRO.equals(e.getMessage()))
        throw e;
      PagoRealizado registrado = pagoRepetido(clave, origenId, token, monto);
      if (registrado != null)
        return registrado;
      throw e;
    }
  }

  // RF19: el cliente solo ve sus pagos; el empleado, cualquiera.
  public static Pago consultarPago(Sesion sesion, String referencia) throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);
    if (referencia == null || referencia.isBlank())
      throw new Exception(PAGO_NO_EXISTE);

    Pago pago = leer(() -> pagoRepo.getPagoPorReferencia(referencia.trim()));
    validarAccesoPago(sesion, pago);
    return pago;
  }

  // RF20
  public static List<Pago> historialPagos(Sesion sesion, String cuenta) throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);

    String filtro = cuentaHistorial(sesion, cuenta);
    return leer(() -> pagoRepo.getPagos(filtro, LIMITE_HISTORIAL));
  }

  // RF21: solo el empleado; devuelve el dinero al cliente desde la cuenta del comercio,
  // registra el movimiento y deja quién, cuándo y por qué. Un pago se anula una sola vez.
  public static PagoRealizado anularPago(Sesion sesion, String referencia, String motivo) throws Exception {
    autorizarEmpleado(sesion);
    validarMotivo(motivo);
    if (referencia == null || referencia.isBlank())
      throw new Exception(PAGO_NO_EXISTE);

    String motivoAnulacion = motivo.trim();
    LocalDateTime ahora = LocalDateTime.now();

    return enTransaccion(connection -> {
      // La fila del pago queda bloqueada: dos anulaciones simultáneas se esperan y la segunda ve ANULADO.
      Pago pago = pagoRepo.getPagoParaActualizar(connection, referencia.trim());
      validarAnulable(pago);

      Cuenta[] cuentas = bloquearCuentas(connection, pago.cuentaOrigen(), pago.cuentaReceptora());
      Cuenta cliente = cuentas[0];
      Cuenta comercio = cuentas[1];
      double valor = pago.importe().doubleValue();

      if (valor > comercio.getSaldo())
        throw new Exception(SALDO_COMERCIO_INSUFICIENTE);
      validarTipo(connection, ANULACION_QR);

      comercio.setSaldo(comercio.getSaldo() - valor);
      cuentaRepo.updateCuenta(connection, comercio);
      cliente.setSaldo(cliente.getSaldo() + valor);
      cuentaRepo.updateCuenta(connection, cliente);

      Movimiento movimiento = movimientoRepo.registerMovimiento(
        connection, new Movimiento("0", ANULACION_QR, pago.cuentaReceptora(), pago.cuentaOrigen(), valor)
      );
      int idMovimiento = Integer.parseInt(movimiento.getId());
      pagoRepo.anularPago(connection, pago.id(), sesion.codigo(), motivoAnulacion, ahora, idMovimiento);

      Pago anulado = new Pago(
        pago.id(), pago.referencia(), pago.cuentaOrigen(), pago.idEstablecimiento(), pago.comercio(), pago.ruc(),
        pago.cuentaReceptora(), pago.idQr(), pago.importe(), pago.moneda(), Pago.ANULADO, pago.claveIdempotencia(),
        pago.idMovimiento(), pago.fechaPago(), sesion.codigo(), motivoAnulacion, ahora, idMovimiento
      );
      return new PagoRealizado(anulado, cliente.getSaldo(), false);
    });
  }

  // --- Reglas (sin base de datos)

  public static void autorizarEmpleado(Sesion sesion) throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);
    if (sesion.esCliente())
      throw new Exception(MovimientoController.NO_PERMITIDA);
  }

  public static void autorizarCliente(Sesion sesion) throws Exception {
    if (sesion == null)
      throw new Exception(MovimientoController.TOKEN_INVALIDO);
    if (!sesion.esCliente())
      throw new Exception(MovimientoController.NO_PERMITIDA);
  }

  // QR01 a QR04 y QR11. Un QR que expira justo ahora ya está expirado.
  public static void validarQr(CodigoQr qr, Establecimiento e, LocalDateTime ahora) throws Exception {
    if (qr == null)
      throw new Exception(QR_NO_EXISTE);
    if (!LoginController.ACTIVO.equalsIgnoreCase(qr.estado()))
      throw new Exception(QR_INACTIVO);
    if (qr.fechaExpiracion() != null && !ahora.isBefore(qr.fechaExpiracion()))
      throw new Exception(QR_EXPIRADO);
    if (e == null || !LoginController.ACTIVO.equalsIgnoreCase(e.estado()))
      throw new Exception(COMERCIO_INACTIVO);
  }

  public static void validarDatosEstablecimiento(
    String nombre, String ruc, String direccion, String telefono, String correo, String cuentaReceptora
  ) throws Exception {
    obligatorio("nombre", nombre, 120);
    obligatorio("RUC", ruc, 20);
    obligatorio("dirección", direccion, 200);
    obligatorio("cuenta receptora", cuentaReceptora, 30);
    largo("teléfono", telefono, 20);
    largo("correo", correo, 120);

    if (!RUC.matcher(ruc.trim()).matches())
      throw new Exception(RUC_INVALIDO);
    if (opcional(correo) != null && !CORREO.matcher(correo.trim()).matches())
      throw new Exception(CORREO_INVALIDO);
  }

  public static void validarClaveIdempotencia(String clave) throws Exception {
    if (clave == null || clave.isBlank() || clave.trim().length() > 64)
      throw new Exception(CLAVE_IDEMPOTENCIA_INVALIDA);
  }

  public static void validarMotivo(String motivo) throws Exception {
    if (motivo == null || motivo.isBlank() || motivo.trim().length() > 200)
      throw new Exception(MOTIVO_INVALIDO);
  }

  public static void validarCuentaOrigen(String origen, String cuentaReceptora) throws Exception {
    if (origen.equals(cuentaReceptora))
      throw new Exception(CUENTA_PROPIA);
  }

  // El cliente siempre ve su propia cuenta; el empleado la indicada o todas (null) si está vacía.
  public static String cuentaHistorial(Sesion sesion, String cuenta) {
    if (sesion.esCliente())
      return sesion.codigo();
    return opcional(cuenta);
  }

  // Para el cliente, un pago de otra cuenta es igual que uno inexistente.
  public static void validarAccesoPago(Sesion sesion, Pago pago) throws Exception {
    if (pago == null || (sesion.esCliente() && !sesion.codigo().equals(pago.cuentaOrigen())))
      throw new Exception(PAGO_NO_EXISTE);
  }

  public static void validarAnulable(Pago pago) throws Exception {
    if (pago == null)
      throw new Exception(PAGO_NO_EXISTE);
    if (Pago.ANULADO.equals(pago.estado()))
      throw new Exception(PAGO_YA_ANULADO);
    if (!Pago.PAGADO.equals(pago.estado()))
      throw new Exception(PAGO_NO_ANULABLE);
  }

  // --- Apoyo

  // The same key is only a resubmit when payer, QR and amount all match; otherwise it is
  // a different payment reusing the key, which is rejected.
  private static PagoRealizado pagoRepetido(String clave, String origenId, String token, BigDecimal monto)
      throws Exception {
    Pago pago = leer(() -> pagoRepo.getPagoPorClave(clave));
    if (pago == null)
      return null;
    if (!origenId.equals(pago.cuentaOrigen()) || pago.importe().compareTo(monto) != 0)
      throw new Exception(CLAVE_IDEMPOTENCIA_USADA);
    CodigoQr qr = leer(() -> {
      try (Connection connection = DBConfig.getConnection()) {
        return establecimientoRepo.getCodigoQrPorToken(connection, token);
      }
    });
    if (qr == null || qr.id() != pago.idQr())
      throw new Exception(CLAVE_IDEMPOTENCIA_USADA);

    Cuenta origen = leer(() -> cuentaRepo.getCuenta(origenId));
    return new PagoRealizado(pago, origen.getSaldo(), true);
  }

  private record QrVigente(CodigoQr qr, Establecimiento establecimiento) {
  }

  // QR del token y su establecimiento (con el token), si los dos están vigentes.
  private static QrVigente qrVigente(Connection connection, String token) throws Exception {
    CodigoQr qr = establecimientoRepo.getCodigoQrPorToken(connection, token);
    Establecimiento e = qr == null ? null : establecimientoRepo.getEstablecimiento(connection, qr.idEstablecimiento());
    validarQr(qr, e, LocalDateTime.now());
    return new QrVigente(qr, conToken(e, qr.token()));
  }

  // Bloquea la cuenta del cliente y la del comercio en orden de número, como las
  // transferencias, para que dos operaciones cruzadas no se esperen mutuamente.
  // Devuelve {cliente, comercio}.
  private static Cuenta[] bloquearCuentas(Connection connection, String cliente, String comercio) throws Exception {
    Cuenta c;
    Cuenta m;
    if (cliente.compareTo(comercio) < 0) {
      c = bloquearCliente(connection, cliente);
      m = bloquearComercio(connection, comercio);
    } else {
      m = bloquearComercio(connection, comercio);
      c = bloquearCliente(connection, cliente);
    }
    return new Cuenta[] { c, m };
  }

  private static Cuenta bloquearCliente(Connection connection, String id) throws Exception {
    return MovimientoController.bloquear(
      connection, id, MovimientoController.CUENTA_NO_EXISTE, MovimientoController.CUENTA_INACTIVA
    );
  }

  private static Cuenta bloquearComercio(Connection connection, String id) throws Exception {
    return MovimientoController.bloquear(connection, id, CUENTA_COMERCIO_INACTIVA, CUENTA_COMERCIO_INACTIVA);
  }

  // Sin esta revisión un tipo inexistente se guardaría como NULL y el movimiento no se vería.
  private static void validarTipo(Connection connection, String tipo) throws Exception {
    if (!movimientoRepo.existeTipoMovimiento(connection, tipo))
      throw new Exception(String.format(TIPO_NO_CONFIGURADO, tipo));
  }

  private static Establecimiento conToken(Establecimiento e, String token) {
    return new Establecimiento(
      e.id(), e.nombre(), e.ruc(), e.direccion(), e.telefono(), e.correo(), e.cuentaReceptora(), e.estado(),
      e.empleadoRegistro(), e.fechaRegistro(), token
    );
  }

  private static void obligatorio(String campo, String valor, int maximo) throws Exception {
    if (valor == null || valor.isBlank())
      throw new Exception(String.format(CAMPO_OBLIGATORIO, campo));
    largo(campo, valor, maximo);
  }

  private static void largo(String campo, String valor, int maximo) throws Exception {
    if (valor != null && valor.trim().length() > maximo)
      throw new Exception(String.format(CAMPO_LARGO, campo, maximo));
  }

  private static String opcional(String valor) {
    return valor == null || valor.isBlank() ? null : valor.trim();
  }

  private interface Operacion<T> {
    T ejecutar(Connection connection) throws Exception;
  }

  private interface Lectura<T> {
    T leer() throws Exception;
  }

  // Igual que MovimientoController.enTransaccion: todo o nada, y los errores de base
  // de datos no se muestran al usuario tal cual.
  private static <T> T enTransaccion(Operacion<T> operacion) throws Exception {
    try (Connection connection = DBConfig.getConnection()) {
      connection.setAutoCommit(false);
      try {
        T resultado = operacion.ejecutar(connection);
        connection.commit();
        return resultado;
      } catch (Exception e) {
        connection.rollback();
        throw e;
      }
    } catch (SQLException e) {
      throw new Exception(MovimientoController.ERROR_REGISTRO);
    }
  }

  private static <T> T leer(Lectura<T> lectura) throws Exception {
    try {
      return lectura.leer();
    } catch (SQLException e) {
      throw new Exception(LoginController.SERVICIO_NO_DISPONIBLE);
    }
  }
}
