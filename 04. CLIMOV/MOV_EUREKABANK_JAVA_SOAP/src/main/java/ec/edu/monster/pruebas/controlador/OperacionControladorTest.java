package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.OperacionControlador;
import ec.edu.monster.modelos.data.Comprobante;
import ec.edu.monster.modelos.data.ConsultaMovimientos;
import ec.edu.monster.modelos.data.Cotizacion;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.SolicitudOperacion;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.enums.TipoOperacion;
import ec.edu.monster.modelos.interfaces.MovimientoRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class OperacionControladorTest {

    /** Repositorio en memoria que recuerda la última solicitud y responde lo que se le indique. */
    private static class RepositorioFalso implements MovimientoRepositorio {
        SolicitudOperacion ultima;
        Resultado<Comprobante> respuesta;
        // revisado y aprobado por Marcos Escobar: moneda de las cuentas consultadas y cotización
        String moneda = "USD";
        Resultado<ConsultaMovimientos> consulta;
        Resultado<Cotizacion> cotizacion;
        final List<String> consultadas = new ArrayList<>();
        final List<String> cotizadas = new ArrayList<>();

        @Override
        public Resultado<ConsultaMovimientos> consultarMovimientos(String token, String cuenta) {
            consultadas.add(cuenta);
            if (consulta != null) {
                return consulta;
            }
            Cuenta datos = new Cuenta(cuenta, "Ana Pérez", moneda, new BigDecimal("500.00"), "ACTIVO");
            return Resultado.ok(new ConsultaMovimientos(datos, Collections.emptyList()), "ok");
        }

        @Override
        public Resultado<Cotizacion> cotizarTransferencia(String token, String origen, String destino, BigDecimal importe) {
            cotizadas.add(origen + " " + destino + " " + importe.toPlainString());
            return cotizacion != null ? cotizacion : Resultado.ok(new Cotizacion(false, importe, moneda, moneda,
                    importe, null, ""), "Cotización realizada correctamente");
        }

        @Override
        public Resultado<Comprobante> registrar(String token, SolicitudOperacion solicitud) {
            ultima = solicitud;
            return respuesta != null ? respuesta
                    : Resultado.ok(new Comprobante(solicitud, "7", new BigDecimal("400.00"), new Date()), "ok");
        }
    }

    private static SesionServicio sesion(Perfil perfil) {
        SesionServicio sesion = new SesionServicio();
        sesion.iniciar(new Sesion("tok", perfil, "Usuario", perfil == Perfil.CLIENTE ? "00100001" : null));
        return sesion;
    }

    @Test
    public void cliente_soloPuedeRetirarOTransferir_ySinClave() {
        OperacionControlador controlador = new OperacionControlador(new RepositorioFalso(), sesion(Perfil.CLIENTE));

        assertFalse(controlador.tiposDisponibles().contains(TipoOperacion.DEPOSITO));
        assertFalse(controlador.pideCuenta());
        assertFalse(controlador.pideClave(TipoOperacion.RETIRO));
        assertEquals(Campo.NINGUNO, controlador.validar(TipoOperacion.DEPOSITO, "", "", "10", "").getCampo());
    }

    @Test
    public void cliente_operaSobreLaCuentaDeSuSesionConClaveVacia() {
        RepositorioFalso repositorio = new RepositorioFalso();
        SesionServicio sesion = sesion(Perfil.CLIENTE);
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion);
        controlador.cargarCuentaCliente();

        SolicitudOperacion solicitud = controlador.preparar(TipoOperacion.RETIRO, "99999999", "", "100", "123456");
        assertTrue(controlador.registrar(solicitud).isExito());

        assertEquals("00100001", repositorio.ultima.getCuenta());
        assertEquals("", repositorio.ultima.getClave());
        assertEquals(new BigDecimal("400.00"), sesion.getCuentaCliente().getSaldo());
    }

    @Test
    public void empleado_debeIngresarLaClaveEnRetiroYTransferencia() {
        OperacionControlador controlador = new OperacionControlador(new RepositorioFalso(), sesion(Perfil.EMPLEADO));

        assertTrue(controlador.pideClave(TipoOperacion.RETIRO));
        assertFalse(controlador.pideClave(TipoOperacion.DEPOSITO));
        ValidacionResultado sinClave = controlador.validar(TipoOperacion.RETIRO, "00100001", "", "50", "");
        assertEquals(Campo.CLAVE, sinClave.getCampo());
        assertTrue(controlador.validar(TipoOperacion.DEPOSITO, "00100001", "", "50", "").isValido());
    }

    @Test
    public void transferencia_rechazaCuentasIguales() {
        OperacionControlador controlador = new OperacionControlador(new RepositorioFalso(), sesion(Perfil.EMPLEADO));

        ValidacionResultado resultado = controlador.validar(TipoOperacion.TRANSFERENCIA, "00100001", "00100001", "10", "123456");

        assertEquals(Campo.DESTINO, resultado.getCampo());
        assertEquals("La cuenta de origen y la de destino deben ser diferentes", resultado.getMensaje());
    }

    @Test
    public void registrar_conTokenInvalido_borraLaSesion() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.respuesta = Resultado.sesionExpirada("expiró");
        SesionServicio sesion = sesion(Perfil.EMPLEADO);
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion);

        SolicitudOperacion solicitud = controlador.preparar(TipoOperacion.DEPOSITO, "00100001", "", "10", "");
        assertTrue(controlador.registrar(solicitud).isSesionExpirada());
        assertNull(sesion.getSesion());
    }

    // ---------- revisado y aprobado por Marcos Escobar: cuentas multimoneda (ECUD3 FA11) ----------

    private static Resultado<Cotizacion> usdAEur() {
        return Resultado.ok(new Cotizacion(true, new BigDecimal("20.00"), "USD", "EUR", new BigDecimal("17.25"),
                new BigDecimal("0.8625"), "2026-12-11"), "Cotización realizada correctamente");
    }

    @Test
    public void transferencia_seCotizaAntesDeConfirmar_yTraeLoQueRecibiraElDestino() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.cotizacion = usdAEur();
        OperacionControlador controlador = new OperacionControlador(repositorio, Sesiones.clienteEn("USD"));

        Resultado<SolicitudOperacion> revisada = controlador.revisar(
                controlador.preparar(TipoOperacion.TRANSFERENCIA, "", "00200001", "20", ""));

        assertTrue(revisada.isExito());
        assertEquals("00100001 00200001 20.00", repositorio.cotizadas.get(0));
        assertTrue(revisada.getDatos().conConversion());
        assertEquals("USD", revisada.getDatos().getMoneda());
        assertEquals("17,25 EUR (tasa 0,8625 al 11/12/2026)",
                ec.edu.monster.utils.Formato.equivalente(revisada.getDatos().getCotizacion().acreditado()));
        assertNull(repositorio.ultima);
    }

    @Test
    public void transferenciaMismaMoneda_noTieneConversion() {
        RepositorioFalso repositorio = new RepositorioFalso();
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion(Perfil.EMPLEADO));

        Resultado<SolicitudOperacion> revisada = controlador.revisar(
                controlador.preparar(TipoOperacion.TRANSFERENCIA, "00100001", "00100002", "20", "123456"));

        assertTrue(revisada.isExito());
        assertFalse(revisada.getDatos().conConversion());
        assertEquals("USD", revisada.getDatos().getMoneda());
        assertEquals("123456", revisada.getDatos().getClave());
    }

    @Test
    public void cotizacionFallida_devuelveElMensajeDelServidor() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.cotizacion = Resultado.error("No fue posible obtener el tipo de cambio, intente más tarde");
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion(Perfil.EMPLEADO));

        Resultado<SolicitudOperacion> revisada = controlador.revisar(
                controlador.preparar(TipoOperacion.TRANSFERENCIA, "00100001", "00200001", "20", "123456"));

        assertFalse(revisada.isExito());
        assertEquals("No fue posible obtener el tipo de cambio, intente más tarde", revisada.getMensaje());
    }

    @Test
    public void cotizacionConTokenInvalido_borraLaSesion() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.cotizacion = Resultado.sesionExpirada("Token inválido o sesión expirada");
        SesionServicio sesion = sesion(Perfil.EMPLEADO);
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion);

        SolicitudOperacion solicitud = controlador.preparar(TipoOperacion.TRANSFERENCIA, "00100001", "00200001", "20", "123456");

        assertTrue(controlador.revisar(solicitud).isSesionExpirada());
        assertNull(sesion.getSesion());
    }

    @Test
    public void clienteEnJpy_noPuedeEscribirDecimales() {
        OperacionControlador controlador = new OperacionControlador(new RepositorioFalso(), Sesiones.clienteEn("JPY"));

        ValidacionResultado conDecimales = controlador.validar(TipoOperacion.RETIRO, "", "", "100.50", "");

        assertEquals(Campo.IMPORTE, conDecimales.getCampo());
        assertEquals("El importe en JPY no admite decimales", conDecimales.getMensaje());
        assertTrue(controlador.validar(TipoOperacion.RETIRO, "", "", "5000", "").isValido());
        assertEquals("JPY", controlador.preparar(TipoOperacion.RETIRO, "", "", "5000", "").getMoneda());
    }

    @Test
    public void clienteDeMonedaDesconocida_soloValidaElFormato() {
        OperacionControlador controlador = new OperacionControlador(new RepositorioFalso(), Sesiones.cliente());

        assertTrue(controlador.validar(TipoOperacion.RETIRO, "", "", "100.50", "").isValido());
        assertNull(controlador.preparar(TipoOperacion.RETIRO, "", "", "100.50", "").getMoneda());
    }

    @Test
    public void depositoDelEmpleado_leeLaMonedaDeLaCuenta_yAplicaLaReglaDeJpy() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.moneda = "JPY";
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion(Perfil.EMPLEADO));

        Resultado<SolicitudOperacion> entero = controlador.revisar(
                controlador.preparar(TipoOperacion.DEPOSITO, "00200002", "", "1000", ""));
        Resultado<SolicitudOperacion> decimal = controlador.revisar(
                controlador.preparar(TipoOperacion.DEPOSITO, "00200002", "", "10.5", ""));

        assertEquals("JPY", entero.getDatos().getMoneda());
        assertEquals("00200002", repositorio.consultadas.get(0));
        assertFalse(decimal.isExito());
        assertEquals("El importe en JPY no admite decimales", decimal.getMensaje());
    }

    @Test
    public void depositoDelEmpleado_siNoSeLeeLaMoneda_sigueSinCodigo() {
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.consulta = Resultado.error("La cuenta no existe");
        OperacionControlador controlador = new OperacionControlador(repositorio, sesion(Perfil.EMPLEADO));

        Resultado<SolicitudOperacion> revisada = controlador.revisar(
                controlador.preparar(TipoOperacion.RETIRO, "00999999", "", "10.5", "123456"));

        assertTrue(revisada.isExito());
        assertNull(revisada.getDatos().getMoneda());
    }

    @Test
    public void retiroDelCliente_noConsultaNada() {
        RepositorioFalso repositorio = new RepositorioFalso();
        OperacionControlador controlador = new OperacionControlador(repositorio, Sesiones.clienteEn("EUR"));

        Resultado<SolicitudOperacion> revisada = controlador.revisar(
                controlador.preparar(TipoOperacion.RETIRO, "", "", "10.5", ""));

        assertEquals("EUR", revisada.getDatos().getMoneda());
        assertTrue(repositorio.consultadas.isEmpty());
        assertTrue(repositorio.cotizadas.isEmpty());
    }
}
