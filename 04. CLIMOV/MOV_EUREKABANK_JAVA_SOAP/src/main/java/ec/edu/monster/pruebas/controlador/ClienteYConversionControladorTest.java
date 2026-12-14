package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/** Mi cuenta (consultarCliente) y ECUD10 (conversión en el servidor): cliente su cuenta, empleado cualquier cuenta. */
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

    // revisado y aprobado por Marcos Escobar: servidor de conversión en memoria
    private final List<String> cuentasConvertidas = new ArrayList<>();
    private final List<BigDecimal> importesConvertidos = new ArrayList<>();
    private Resultado<Conversion> respuestaConversion;

    private final ConversionRepositorio conversiones = new ConversionRepositorio() {
        @Override
        public Resultado<List<Moneda>> listarMonedas() {
            return Resultado.ok(Arrays.asList(new Moneda("EUR", "Euro"), new Moneda("JPY", "Yen japonés")), "ok");
        }

        @Override
        public Resultado<Conversion> convertirMonto(String token, String cuenta, BigDecimal importe, String moneda) {
            cuentasConvertidas.add(cuenta);
            importesConvertidos.add(importe);
            monedasPedidas.add(moneda);
            return respuestaConversion != null ? respuestaConversion
                    : Resultado.ok(new Conversion(cuenta, importe, "USD", moneda, new BigDecimal("161.35"),
                            new BigDecimal("1747.42"), "2026-12-12", new BigDecimal("1221.17"), "Frankfurter"),
                            "Conversión realizada correctamente");
        }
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

    // ---------- revisado y aprobado por Marcos Escobar: ECUD10 con el servidor ----------

    @Test
    public void ecud10_cliente_convierteElMontoDesdeLaCuentaDeSuSesion() {
        Resultado<Conversion> r = new ConversionControlador(conversiones, Sesiones.cliente())
                .convertir("99999999", "10,83", "JPY (Yen japonés)");

        assertTrue(r.isExito());
        assertEquals(Sesiones.CUENTA_CLIENTE, cuentasConvertidas.get(0));
        assertEquals(new BigDecimal("10.83"), importesConvertidos.get(0));
        assertEquals("JPY", monedasPedidas.get(0));
        assertEquals(new BigDecimal("1747.42"), r.getDatos().getImporteConvertido());
        assertEquals(new BigDecimal("1221.17"), r.getDatos().getSaldoRestante());
    }

    @Test
    public void ecud10_empleado_convierteLaCuentaQueEscribe() {
        new ConversionControlador(conversiones, Sesiones.empleado()).convertir(" 00100002 ", "20", "EUR");

        assertEquals("00100002", cuentasConvertidas.get(0));
    }

    @Test
    public void ecud10_validaCuentaImporteYMonedaEnOrdenSinLlamarAlServidor() {
        ConversionControlador empleado = new ConversionControlador(conversiones, Sesiones.empleado());
        ConversionControlador cliente = new ConversionControlador(conversiones, Sesiones.cliente());

        assertEquals(Campo.CUENTA, empleado.validar("12ab", "20", "EUR").getCampo());
        ValidacionResultado importe = cliente.validar(null, "0", "EUR");
        assertEquals(Campo.IMPORTE, importe.getCampo());
        assertEquals("El importe debe ser mayor que cero y tener como máximo dos decimales", importe.getMensaje());
        ValidacionResultado moneda = cliente.validar(null, "20", " ");
        assertEquals(Campo.MONEDA, moneda.getCampo());
        assertEquals("Seleccione la moneda de destino", moneda.getMensaje());
        assertFalse(cliente.convertir(null, "1.555", "EUR").isExito());
        assertTrue(cuentasConvertidas.isEmpty());
    }

    @Test
    public void ecud10_mensajeDelServidorSeMuestraTalCual() {
        respuestaConversion = Resultado.error("El importe supera el saldo disponible");

        Resultado<Conversion> r = new ConversionControlador(conversiones, Sesiones.cliente()).convertir(null, "9000", "EUR");

        assertEquals("El importe supera el saldo disponible", r.getMensaje());
    }

    @Test
    public void ecud10_tokenInvalidoCierraLaSesion() {
        SesionServicio sesion = Sesiones.cliente();
        respuestaConversion = Resultado.sesionExpirada("Su sesión expiró");

        assertTrue(new ConversionControlador(conversiones, sesion).convertir(null, "20", "EUR").isSesionExpirada());
        assertFalse(new ConversionControlador(conversiones, sesion).haySesion());
    }

    @Test
    public void ecud10_sinSesionNoConvierte() {
        assertTrue(new ConversionControlador(conversiones, Sesiones.sinSesion()).convertir(null, "20", "EUR")
                .isSesionExpirada());
        assertTrue(cuentasConvertidas.isEmpty());
    }

    @Test
    public void monedas_vienenDelServidorConSuNombreEntreParentesis() {
        List<Moneda> monedas = new ConversionControlador(conversiones, Sesiones.cliente()).monedas().getDatos();

        assertEquals("EUR (Euro)", monedas.get(0).getEtiqueta());
        assertEquals("JPY", ConversionControlador.codigoMoneda(monedas.get(1).getEtiqueta()));
    }

    // ---------- revisado y aprobado por Marcos Escobar: cuentas multimoneda ----------

    @Test
    public void monedas_sinLaMonedaDeLaCuentaDelCliente() {
        List<Moneda> monedas = new ConversionControlador(conversiones, Sesiones.clienteEn("EUR")).monedas().getDatos();

        assertEquals(1, monedas.size());
        assertEquals("JPY", monedas.get(0).getCodigo());
    }

    @Test
    public void monedas_elEmpleadoVeTodas() {
        assertEquals(2, new ConversionControlador(conversiones, Sesiones.empleado()).monedas().getDatos().size());
    }

    @Test
    public void clienteEnJpy_noConvierteDecimales() {
        Resultado<Conversion> r = new ConversionControlador(conversiones, Sesiones.clienteEn("JPY"))
                .convertir(null, "100.50", "EUR");

        assertFalse(r.isExito());
        assertEquals("El importe en JPY no admite decimales", r.getMensaje());
        assertTrue(cuentasConvertidas.isEmpty());
    }
}
