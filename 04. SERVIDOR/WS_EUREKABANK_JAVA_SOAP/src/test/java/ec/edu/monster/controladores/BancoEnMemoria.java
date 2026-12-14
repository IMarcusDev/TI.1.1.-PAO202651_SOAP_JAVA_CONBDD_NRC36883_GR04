package ec.edu.monster.controladores;

import ec.edu.monster.config.DBConfig;
import ec.edu.monster.modelos.data.Cliente;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.modelos.data.Perfil;
import ec.edu.monster.modelos.data.Usuario;
import ec.edu.monster.modelos.interfaces.ConversionRepository;
import ec.edu.monster.modelos.interfaces.CuentaRepository;
import ec.edu.monster.modelos.interfaces.LoginRepository;
import ec.edu.monster.modelos.interfaces.MovimientoRepository;
import ec.edu.monster.servicios.ExchangeRateProvider;
import ec.edu.monster.servicios.HashService;
import ec.edu.monster.servicios.TasaCambio;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Banco en memoria para probar MovimientoController sin base de datos: implementa los
 * repositorios y entrega una conexión falsa cuyo rollback deshace saldos, movimientos y
 * conversiones. Las cuentas son las del seed multimoneda (migración 005).
 */
class BancoEnMemoria implements MovimientoRepository, CuentaRepository, LoginRepository, ConversionRepository {
  static final String EMPLEADO = "E0000001";
  static final String USD = "00200004";
  static final String EUR = "00200001";
  static final String JPY = "00200002";
  static final String RUB = "00200003";
  static final String USD_2 = "00100001";
  static final String ANULADA = "00100003";

  final Map<String, Cuenta> cuentas = new LinkedHashMap<>();
  final Map<String, String> claves = new HashMap<>();
  final List<Movimiento> movimientos = new ArrayList<>();
  final List<Conversion> conversiones = new ArrayList<>();
  int commits = 0;
  int rollbacks = 0;

  private Map<String, Double> saldosAntes;
  private int movimientosAntes;
  private int conversionesAntes;

  BancoEnMemoria() {
    cuenta(USD, 480.00, "ACTIVO", "USD", "777777");
    cuenta(EUR, 267.25, "ACTIVO", "EUR", "333333");
    cuenta(JPY, 30000, "ACTIVO", "JPY", "444444");
    cuenta(RUB, 15000.00, "ACTIVO", "RUB", "555555");
    cuenta(USD_2, 500.00, "ACTIVO", "USD", "123456");
    cuenta(ANULADA, 0, "ANULADO", "USD", "111111");
  }

  private void cuenta(String id, double saldo, String estado, String moneda, String clave) {
    cuentas.put(id, new Cuenta(id, saldo, estado, moneda));
    claves.put(id, clave);
  }

  /** Instala el banco en MovimientoController y en DBConfig. */
  BancoEnMemoria instalar() {
    MovimientoController.usarRepositorios(this, this, this, this);
    DBConfig.usarFuente(this::conexion);
    return this;
  }

  static void desinstalar() {
    MovimientoController.restaurarRepositorios();
    DBConfig.usarFuente(null);
  }

  double saldo(String id) {
    return cuentas.get(id).getSaldo();
  }

  // --- Conexión falsa: solo transacciones

  private Connection conexion() {
    return (Connection) Proxy.newProxyInstance(
      Connection.class.getClassLoader(), new Class<?>[] { Connection.class }, (proxy, metodo, args) -> {
        switch (metodo.getName()) {
          case "setAutoCommit" -> {
            if (!(Boolean) args[0])
              iniciar();
            return null;
          }
          case "commit" -> {
            commits++;
            return null;
          }
          case "rollback" -> {
            deshacer();
            return null;
          }
          case "close" -> {
            return null;
          }
          case "isClosed" -> {
            return false;
          }
          case "hashCode" -> {
            return System.identityHashCode(proxy);
          }
          case "equals" -> {
            return proxy == args[0];
          }
          case "toString" -> {
            return "ConexionFalsa";
          }
          default -> throw new UnsupportedOperationException(metodo.getName());
        }
      });
  }

  private void iniciar() {
    saldosAntes = new HashMap<>();
    cuentas.forEach((id, c) -> saldosAntes.put(id, c.getSaldo()));
    movimientosAntes = movimientos.size();
    conversionesAntes = conversiones.size();
  }

  private void deshacer() {
    rollbacks++;
    saldosAntes.forEach((id, saldo) -> cuentas.get(id).setSaldo(saldo));
    movimientos.subList(movimientosAntes, movimientos.size()).clear();
    conversiones.subList(conversionesAntes, conversiones.size()).clear();
  }

  private static Cuenta copia(Cuenta c) {
    return c == null ? null : new Cuenta(c.getId(), c.getSaldo(), c.getEstado(), c.getMoneda());
  }

  // --- CuentaRepository

  @Override
  public Cuenta getCuenta(String id) throws Exception {
    Cuenta c = copia(cuentas.get(id));
    if (c == null)
      throw new Exception("La cuenta no existe");
    return c;
  }

  @Override
  public Cuenta getCuentaParaActualizar(Connection connection, String id) {
    return copia(cuentas.get(id));
  }

  @Override
  public Cuenta updateCuenta(Connection connection, Cuenta c) {
    cuentas.get(c.getId()).setSaldo(c.getSaldo());
    return c;
  }

  // --- MovimientoRepository

  @Override
  public List<Movimiento> getMovimientosByUserId(String id) {
    return movimientos.stream()
      .filter(m -> id.equals(m.getCuentaOrigen()) || id.equals(m.getCuentaDestino()))
      .toList();
  }

  @Override
  public Movimiento registerMovimiento(Connection connection, Movimiento m) {
    m.setId(String.valueOf(100 + movimientos.size()));
    movimientos.add(m);
    return m;
  }

  @Override
  public boolean existeTipoMovimiento(Connection connection, String nombre) {
    return true;
  }

  // --- ConversionRepository

  @Override
  public void registrarConversion(Connection connection, Conversion c) {
    conversiones.add(c);
  }

  // --- LoginRepository

  @Override
  public Perfil getPerfil(String username) throws Exception {
    throw new Exception("No usado en estas pruebas");
  }

  @Override
  public Usuario getUsuario(String id) throws Exception {
    if (EMPLEADO.equals(id))
      return new Usuario(id, "Cajero", "ACTIVO", "Empleado");
    if (cuentas.containsKey(id))
      return new Usuario(id, "Titular " + id, "ACTIVO", "Cliente");
    throw new Exception("El usuario no existe");
  }

  @Override
  public Perfil getPerfilById(String id) throws Exception {
    if (!claves.containsKey(id))
      throw new Exception("El perfil no existe");
    return new Perfil(id, id, HashService.hashPassword(claves.get(id)));
  }

  @Override
  public Cliente getCliente(String id) throws Exception {
    throw new Exception("No usado en estas pruebas");
  }

  // --- Proveedor de tasas falso

  /** Tasas fijas por par; si error no es null, falla con ese mensaje. Nunca sale a internet. */
  static class TasasFalsas implements ExchangeRateProvider {
    final Map<String, String> tasas = new HashMap<>(Map.of(
      "USD/EUR", "0.8625",
      "EUR/JPY", "174.47",
      "JPY/USD", "0.0064",
      "RUB/USD", "0.012104",
      "EUR/USD", "1.1594"
    ));
    int llamadas = 0;
    String error = null;

    @Override
    public TasaCambio obtenerTasa(String origen, String destino) throws Exception {
      llamadas++;
      if (error != null)
        throw new Exception(error);
      String tasa = tasas.get(origen + "/" + destino);
      if (tasa == null)
        throw new Exception(MONEDA_NO_ADMITIDA);
      return new TasaCambio(origen, destino, new BigDecimal(tasa), LocalDate.of(2026, 12, 13), PROVEEDOR);
    }
  }
}
