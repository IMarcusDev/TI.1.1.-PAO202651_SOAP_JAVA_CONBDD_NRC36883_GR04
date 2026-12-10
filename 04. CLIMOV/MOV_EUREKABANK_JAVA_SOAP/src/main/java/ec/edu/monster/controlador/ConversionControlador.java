package ec.edu.monster.controlador;

import ec.edu.monster.integracion.ExchangeRateProvider;
import ec.edu.monster.integracion.MonedaNoSoportadaException;
import ec.edu.monster.integracion.TasaCambio;
import ec.edu.monster.integracion.TasaCambioException;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Mashup de la Parte 1 (RF08-RF09): el saldo sale del servidor SOAP y la tasa de una API REST externa.
 * La moneda base siempre es USD y nada se guarda. Cliente: su cuenta de sesión; Empleado: cualquier cuenta.
 */
public class ConversionControlador extends ControladorConSesion {

    /** Monedas ofrecidas (las mismas de la web, confirmadas contra Frankfurter). */
    public static final List<String> MONEDAS = Collections.unmodifiableList(
            Arrays.asList("EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY"));
    static final String MONEDA_VACIA = "Seleccione la moneda de destino";

    private final ClienteControlador cliente;
    private final ExchangeRateProvider tasas;

    public ConversionControlador(ClienteRepositorio repositorio, ExchangeRateProvider tasas, SesionServicio sesion) {
        super(sesion);
        this.cliente = new ClienteControlador(repositorio, sesion);
        this.tasas = tasas;
    }

    public List<String> monedas() {
        return MONEDAS;
    }

    public String errorCuenta(String cuentaIngresada) {
        return cliente.errorCuenta(cuentaIngresada);
    }

    /** Se ejecuta fuera del hilo principal: consulta el saldo y luego la tasa. */
    public Resultado<Conversion> convertir(String cuentaIngresada, String monedaDestino) {
        String moneda = monedaDestino == null ? "" : monedaDestino.trim().toUpperCase(Locale.ROOT);
        if (moneda.isEmpty()) {
            return Resultado.error(MONEDA_VACIA);
        }
        if (!MONEDAS.contains(moneda)) {
            return Resultado.error(new MonedaNoSoportadaException(moneda).getMessage());
        }

        Resultado<ConsultaCliente> datos = cliente.consultar(cuentaIngresada);
        if (!datos.isExito()) {
            return datos.isSesionExpirada() ? Resultado.sesionExpirada(datos.getMensaje())
                    : Resultado.error(datos.getMensaje());
        }
        Cuenta cuenta = datos.getDatos().getCuenta();
        if (cuenta.getSaldo() == null) {
            return Resultado.error("No se pudo consultar el saldo de la cuenta");
        }

        try {
            TasaCambio tasa = tasas.obtenerTasa(moneda);
            BigDecimal resultado = cuenta.getSaldo().multiply(tasa.getTasa()).setScale(2, RoundingMode.HALF_EVEN);
            return Resultado.ok(new Conversion(cuenta, moneda, tasa.getTasa(), resultado, tasa.getFecha(),
                    tasa.isDesactualizada()), "");
        } catch (TasaCambioException e) {
            return Resultado.error(e.getMessage());
        }
    }
}
