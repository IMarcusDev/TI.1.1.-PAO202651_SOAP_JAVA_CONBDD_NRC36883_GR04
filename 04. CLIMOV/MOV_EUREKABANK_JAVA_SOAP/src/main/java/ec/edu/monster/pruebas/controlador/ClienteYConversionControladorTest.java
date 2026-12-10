package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.integracion.ExchangeRateProvider;
import ec.edu.monster.integracion.ServicioNoDisponibleException;
import ec.edu.monster.integracion.TasaCambio;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** RF02-RF04 (Mi cuenta) y RF08-RF09 (conversión) con S8: cliente su cuenta, empleado cualquier cuenta. */
public class ClienteYConversionControladorTest {

    private final List<String> cuentasConsultadas = new ArrayList<>();
    private Resultado<ConsultaCliente> respuesta;
    private final List<String> monedasPedidas = new ArrayList<>();

    private final ClienteRepositorio repositorio = (token, cuenta) -> {
        cuentasConsultadas.add(cuenta);
        if (respuesta != null) {
            return respuesta;
        }
        return Resultado.ok(new ConsultaCliente("Ana", "Pérez", "0102030405", "Quito", "ACTIVO",
                new Cuenta(cuenta, "Ana Pérez", "USD", new BigDecimal("2.50"), "ACTIVO")), "ok");
    };

    private TasaCambio tasa = new TasaCambio("USD", "JPY", new BigDecimal("160.77"), "2026-12-08", false);
    private final ExchangeRateProvider tasas = moneda -> {
        monedasPedidas.add(moneda);
        if (tasa == null) {
            throw new ServicioNoDisponibleException(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE);
        }
        return tasa;
    };

    @Test
    public void rf02_cliente_consultaSuCuentaDeSesionAunqueEscribaOtra() {
        SesionServicio sesion = Sesiones.cliente();
        Resultado<ConsultaCliente> r = new ClienteControlador(repositorio, sesion).consultar("99999999");

        assertTrue(r.isExito());
        assertEquals(Sesiones.CUENTA_CLIENTE, cuentasConsultadas.get(0));
        assertEquals(new BigDecimal("2.50"), sesion.getCuentaCliente().getSaldo());
    }

    @Test
    public void rf02_empleado_validaLaCuentaAntesDeConsultar() {
        ClienteControlador c = new ClienteControlador(repositorio, Sesiones.empleado());

        assertFalse(c.consultar("12ab").isExito());
        assertTrue(cuentasConsultadas.isEmpty());
        assertTrue(c.consultar(" 00100002 ").isExito());
        assertEquals("00100002", cuentasConsultadas.get(0));
    }

    @Test
    public void sinSesion_noConsulta() {
        assertTrue(new ClienteControlador(repositorio, Sesiones.sinSesion()).consultar("00100001").isSesionExpirada());
        assertTrue(cuentasConsultadas.isEmpty());
    }

    @Test
    public void rf09_convierteElSaldoConRedondeoBancario() {
        ConversionControlador c = new ConversionControlador(repositorio, tasas, Sesiones.cliente());

        Resultado<Conversion> r = c.convertir(null, "jpy");

        assertTrue(r.isExito());
        // 2.50 x 160.77 = 401.925 -> HALF_EVEN = 401.92 (mismo caso que la web)
        assertEquals(new BigDecimal("401.92"), r.getDatos().getResultado());
        assertEquals("JPY", r.getDatos().getMonedaDestino());
        assertEquals("2026-12-08", r.getDatos().getFechaTasa());
        assertFalse(r.getDatos().isDesactualizada());
    }

    @Test
    public void monedas_seMuestranConSuNombreEntreParentesis() {
        ConversionControlador c = new ConversionControlador(repositorio, tasas, Sesiones.cliente());

        assertEquals(java.util.Arrays.asList("EUR (Euro)", "GBP (Libra esterlina)", "JPY (Yen japonés)",
                "CAD (Dólar canadiense)", "MXN (Peso mexicano)", "BRL (Real brasileño)", "CHF (Franco suizo)",
                "CNY (Yuan chino)"), c.etiquetasMonedas());
    }

    @Test
    public void monedaElegidaPorSuEtiqueta_seConvierteConSuCodigo() {
        Resultado<Conversion> r = new ConversionControlador(repositorio, tasas, Sesiones.cliente())
                .convertir(null, "JPY (Yen japonés)");

        assertTrue(r.isExito());
        assertEquals("JPY", monedasPedidas.get(0));
    }

    @Test
    public void monedaNoOfrecida_seRechazaSinConsultarNada() {
        ConversionControlador c = new ConversionControlador(repositorio, tasas, Sesiones.cliente());

        assertFalse(c.convertir(null, "XYZ").isExito());
        assertFalse(c.convertir(null, "").isExito());
        assertTrue(cuentasConsultadas.isEmpty());
        assertTrue(monedasPedidas.isEmpty());
    }

    @Test
    public void servicioDeTasasCaido_informaSinBloquear() {
        tasa = null;
        Resultado<Conversion> r = new ConversionControlador(repositorio, tasas, Sesiones.cliente()).convertir(null, "EUR");

        assertFalse(r.isExito());
        assertEquals(ExchangeRateProvider.SERVICIO_NO_DISPONIBLE, r.getMensaje());
    }

    @Test
    public void tasaDeRespaldo_seMarcaComoDesactualizada() {
        tasa = tasa.comoDesactualizada();

        assertTrue(new ConversionControlador(repositorio, tasas, Sesiones.cliente())
                .convertir(null, "JPY").getDatos().isDesactualizada());
    }

    @Test
    public void cuentaInexistente_muestraElMensajeDelServidorYNoPideTasa() {
        respuesta = Resultado.error("La cuenta no existe");

        Resultado<Conversion> r = new ConversionControlador(repositorio, tasas, Sesiones.empleado())
                .convertir("00109999", "EUR");

        assertEquals("La cuenta no existe", r.getMensaje());
        assertTrue(monedasPedidas.isEmpty());
    }
}
