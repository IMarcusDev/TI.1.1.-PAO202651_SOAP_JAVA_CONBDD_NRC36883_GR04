package ec.edu.monster.controladores;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.interfaces.AgenciaRepository;
import ec.edu.monster.modelos.repositorios.AgenciaImplRepository;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Agencias del banco (Parte 3 del taller Mashup): el mapa público de agencias activas
 * y la administración de agencias por el empleado.
 *
 * El mapa no pide sesión: solo recibe agencias ACTIVA con coordenadas válidas. Una
 * agencia activa con coordenadas inválidas se excluye y se registra en el log del
 * servidor solo con su código (MAP12).
 */
public class AgenciaController {
  private static final Logger LOG = Logger.getLogger(AgenciaController.class.getName());
  private static final AgenciaRepository agenciaRepo = new AgenciaImplRepository();

  public static final String CODIGO_INVALIDO =
    "El código de agencia debe tener el formato AGE seguido de 3 dígitos (por ejemplo AGE001)";
  public static final String CODIGO_DUPLICADO = "El código de agencia ya existe";
  public static final String AGENCIA_NO_EXISTE = "La agencia no existe";
  public static final String ESTADO_INVALIDO = "El estado debe ser ACTIVA o INACTIVA";
  public static final String LATITUD_INVALIDA = "La latitud debe estar entre -90 y 90";
  public static final String LONGITUD_INVALIDA = "La longitud debe estar entre -180 y 180";
  public static final String COORDENADAS_CERO = "Las coordenadas no pueden ser 0, 0";
  public static final String DECIMALES_INVALIDOS = "La %s admite como máximo 7 decimales";
  public static final String CORREO_INVALIDO = PagoQrController.CORREO_INVALIDO;
  public static final String CAMPO_OBLIGATORIO = PagoQrController.CAMPO_OBLIGATORIO;
  public static final String CAMPO_LARGO = PagoQrController.CAMPO_LARGO;
  public static final int MAXIMO_DECIMALES = 7;

  private static final Pattern CODIGO = Pattern.compile("AGE\\d{3}");
  private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
  private static final BigDecimal LATITUD_MAXIMA = new BigDecimal("90");
  private static final BigDecimal LONGITUD_MAXIMA = new BigDecimal("180");

  // --- Operaciones

  // MAP02, MAP04 y MAP12: público, sin sesión.
  public static List<Agencia> listarAgenciasActivas() throws Exception {
    return agenciasVisibles(leer(() -> agenciaRepo.getAgencias(Agencia.ACTIVA)));
  }

  // MAP03: la agencia nueva queda ACTIVA y aparece en la siguiente consulta del mapa.
  public static Agencia registrarAgencia(
    Sesion sesion, String codigo, String nombre, String direccion, String ciudad, String provincia, String telefono,
    String correo, BigDecimal latitud, BigDecimal longitud, String horario, String servicios
  ) throws Exception {
    PagoQrController.autorizarEmpleado(sesion);
    validarDatosAgencia(
      codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud, longitud, horario, servicios
    );

    Agencia nueva = new Agencia(
      0, normalizarCodigo(codigo), nombre.trim(), direccion.trim(), ciudad.trim(), provincia.trim(), opcional(telefono),
      opcional(correo), latitud, longitud, opcional(horario), opcional(servicios), Agencia.ACTIVA, sesion.codigo(),
      LocalDateTime.now().withNano(0)
    );

    return enTransaccion(connection -> {
      if (agenciaRepo.existeCodigo(connection, nueva.codigo()))
        throw new Exception(CODIGO_DUPLICADO);
      try {
        return agenciaRepo.registerAgencia(connection, nueva);
      } catch (SQLIntegrityConstraintViolationException e) {
        // Dos registros simultáneos con el mismo código: el segundo choca con la restricción UNIQUE.
        throw new Exception(CODIGO_DUPLICADO);
      }
    });
  }

  // Solo Empleado: todas las agencias, activas e inactivas.
  public static List<Agencia> listarAgencias(Sesion sesion) throws Exception {
    PagoQrController.autorizarEmpleado(sesion);
    return leer(() -> agenciaRepo.getAgencias(null));
  }

  public static Agencia cambiarEstadoAgencia(Sesion sesion, String codigo, String estado) throws Exception {
    PagoQrController.autorizarEmpleado(sesion);
    String nuevoEstado = normalizarEstado(estado);
    if (codigo == null || codigo.isBlank())
      throw new Exception(AGENCIA_NO_EXISTE);
    String buscado = codigo.trim().toUpperCase(Locale.ROOT);

    return enTransaccion(connection -> {
      Agencia a = agenciaRepo.getAgenciaParaActualizar(connection, buscado);
      if (a == null)
        throw new Exception(AGENCIA_NO_EXISTE);
      agenciaRepo.actualizarEstado(connection, a.id(), nuevoEstado);

      return new Agencia(
        a.id(), a.codigo(), a.nombre(), a.direccion(), a.ciudad(), a.provincia(), a.telefono(), a.correo(),
        a.latitud(), a.longitud(), a.horario(), a.servicios(), nuevoEstado, a.empleadoRegistro(), a.fechaRegistro()
      );
    });
  }

  // --- Reglas (sin base de datos)

  // Latitud en [-90, 90], longitud en [-180, 180] y no las dos en 0 (valor típico de un dato sin cargar).
  public static boolean coordenadasValidas(BigDecimal latitud, BigDecimal longitud) {
    if (latitud == null || longitud == null)
      return false;
    if (latitud.abs().compareTo(LATITUD_MAXIMA) > 0 || longitud.abs().compareTo(LONGITUD_MAXIMA) > 0)
      return false;
    return latitud.signum() != 0 || longitud.signum() != 0;
  }

  public static void validarCoordenadas(BigDecimal latitud, BigDecimal longitud) throws Exception {
    if (latitud == null)
      throw new Exception(String.format(CAMPO_OBLIGATORIO, "latitud"));
    if (longitud == null)
      throw new Exception(String.format(CAMPO_OBLIGATORIO, "longitud"));
    if (latitud.abs().compareTo(LATITUD_MAXIMA) > 0)
      throw new Exception(LATITUD_INVALIDA);
    if (longitud.abs().compareTo(LONGITUD_MAXIMA) > 0)
      throw new Exception(LONGITUD_INVALIDA);
    if (!coordenadasValidas(latitud, longitud))
      throw new Exception(COORDENADAS_CERO);
    // Las columnas son DECIMAL(10,7): más decimales se redondearían en silencio.
    if (latitud.stripTrailingZeros().scale() > MAXIMO_DECIMALES)
      throw new Exception(String.format(DECIMALES_INVALIDOS, "latitud"));
    if (longitud.stripTrailingZeros().scale() > MAXIMO_DECIMALES)
      throw new Exception(String.format(DECIMALES_INVALIDOS, "longitud"));
  }

  // Devuelve el código sin espacios y en mayúsculas.
  public static String normalizarCodigo(String codigo) throws Exception {
    if (codigo == null || codigo.isBlank())
      throw new Exception(String.format(CAMPO_OBLIGATORIO, "código"));
    String normalizado = codigo.trim().toUpperCase(Locale.ROOT);
    if (!CODIGO.matcher(normalizado).matches())
      throw new Exception(CODIGO_INVALIDO);
    return normalizado;
  }

  public static String normalizarEstado(String estado) throws Exception {
    String normalizado = estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT);
    if (!Agencia.ACTIVA.equals(normalizado) && !Agencia.INACTIVA.equals(normalizado))
      throw new Exception(ESTADO_INVALIDO);
    return normalizado;
  }

  public static void validarDatosAgencia(
    String codigo, String nombre, String direccion, String ciudad, String provincia, String telefono, String correo,
    BigDecimal latitud, BigDecimal longitud, String horario, String servicios
  ) throws Exception {
    normalizarCodigo(codigo);
    obligatorio("nombre", nombre, 100);
    obligatorio("dirección", direccion, 200);
    obligatorio("ciudad", ciudad, 80);
    obligatorio("provincia", provincia, 80);
    largo("teléfono", telefono, 20);
    largo("correo", correo, 120);
    largo("horario", horario, 150);
    largo("servicios", servicios, 500);

    if (opcional(correo) != null && !CORREO.matcher(correo.trim()).matches())
      throw new Exception(CORREO_INVALIDO);
    validarCoordenadas(latitud, longitud);
  }

  // Lo que ve el mapa: solo agencias ACTIVA con coordenadas válidas. Las activas con
  // coordenadas inválidas se registran (solo el código, nunca coordenadas).
  public static List<Agencia> agenciasVisibles(List<Agencia> agencias) {
    List<Agencia> visibles = new ArrayList<>();
    for (Agencia a : agencias) {
      if (!Agencia.ACTIVA.equals(a.estado()))
        continue;
      if (coordenadasValidas(a.latitud(), a.longitud()))
        visibles.add(a);
      else
        LOG.warning("Agencia " + a.codigo() + " excluida del mapa: coordenadas inválidas");
    }
    return visibles;
  }

  // --- Apoyo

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

  // Igual que PagoQrController.enTransaccion: todo o nada, y los errores de base de
  // datos no se muestran al usuario tal cual.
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
