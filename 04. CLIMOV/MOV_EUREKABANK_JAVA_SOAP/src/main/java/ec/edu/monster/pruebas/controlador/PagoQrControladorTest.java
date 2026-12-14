package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.PagoQrControlador;
import ec.edu.monster.modelos.data.CodigoQr;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.pruebas.apoyo.RepositorioPagoQrFalso;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

/** QR01-QR12 del lado del móvil y la regla S5 (una clave por escaneo, solicitud cerrada tras pagar). */
public class PagoQrControladorTest {

    private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

    private final RepositorioPagoQrFalso repositorio = new RepositorioPagoQrFalso();
    private final AtomicInteger contador = new AtomicInteger();

    private PagoQrControlador controlador(SesionServicio sesion) {
        return new PagoQrControlador(repositorio, sesion, () -> "clave-" + contador.incrementAndGet());
    }

    @Test
    public void qr01_codigoValido_identificaElComercioYAbreUnaSolicitud() {
        PagoQrControlador c = controlador(Sesiones.cliente());

        Resultado<?> resultado = c.abrir("  " + QR + " ");

        assertTrue(resultado.isExito());
        assertEquals("Tienda Sol", c.getSolicitud().getComercio().getNombre());
        assertEquals("clave-1", c.getSolicitud().getClaveIdempotencia());
        assertFalse(c.getSolicitud().estaCerrada());
    }

    @Test
    public void formatoInvalido_seRechazaSinConsultarAlServidor() {
        PagoQrControlador c = controlador(Sesiones.cliente());

        Resultado<?> resultado = c.abrir("00100001|500.00");

        assertFalse(resultado.isExito());
        assertEquals(CodigoQr.FORMATO_INVALIDO, resultado.getMensaje());
        assertEquals(0, repositorio.consultasQr);
        assertNull(c.getSolicitud());
    }

    @Test
    public void qr02a04_elServidorRechazaElCodigo_noQuedaSolicitudAbierta() {
        repositorio.respuestaQr = Resultado.error("El código QR no está activo");
        PagoQrControlador c = controlador(Sesiones.cliente());

        Resultado<?> resultado = c.abrir(QR);

        assertEquals("El código QR no está activo", resultado.getMensaje());
        assertNull(c.getSolicitud());
    }

    @Test
    public void qr05_importeValido_pagaConLaClaveDeLaSolicitudYCierraLaSolicitud() {
        SesionServicio sesion = Sesiones.cliente();
        PagoQrControlador c = controlador(sesion);
        c.abrir(QR);

        Resultado<Pago> resultado = c.pagar("12,5");

        assertTrue(resultado.isExito());
        assertEquals(new BigDecimal("12.50"), repositorio.importes.get(0));
        assertEquals("clave-1", repositorio.claves.get(0));
        assertTrue(c.getSolicitud().estaCerrada());
        assertEquals("PQ-1", c.getSolicitud().getPago().getReferencia());
    }

    @Test
    public void qr06_importeNegativoOCero_seRechazaSinLlamarAlServidor() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);

        assertFalse(c.pagar("-5").isExito());
        assertFalse(c.pagar("0").isExito());
        assertFalse(c.pagar("1.234").isExito());
        assertTrue(repositorio.claves.isEmpty());
    }

    @Test
    public void reintentoTrasUnError_reutilizaLaMismaClave() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);
        repositorio.respuestaPago = Resultado.error("No se pudo conectar con el servidor");
        c.pagar("10");
        repositorio.respuestaPago = null;

        assertTrue(c.pagar("10").isExito());

        assertEquals(2, repositorio.claves.size());
        assertEquals(repositorio.claves.get(0), repositorio.claves.get(1));
    }

    @Test
    public void s5_trasPagar_otroPagoEnLaMismaSolicitudSeRechazaSinLlamarAlServidor() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);
        c.pagar("10");

        Resultado<Pago> segundo = c.pagar("10");

        assertFalse(segundo.isExito());
        assertEquals(PagoQrControlador.PAGO_REALIZADO, segundo.getMensaje());
        assertEquals(1, repositorio.claves.size());
    }

    @Test
    public void s5_unNuevoEscaneoAbreOtraSolicitudConOtraClave() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);
        c.pagar("10");

        c.abrir(QR);
        assertTrue(c.pagar("10").isExito());

        assertEquals(2, repositorio.claves.size());
        assertNotEquals(repositorio.claves.get(0), repositorio.claves.get(1));
    }

    @Test
    public void pagarSinEscanear_pideElCodigo() {
        Resultado<Pago> resultado = controlador(Sesiones.cliente()).pagar("10");

        assertEquals(PagoQrControlador.SIN_SOLICITUD, resultado.getMensaje());
        assertTrue(repositorio.claves.isEmpty());
    }

    @Test
    public void qr07_laCuentaDeOrigenEsLaDeLaSesion() {
        assertEquals(Sesiones.CUENTA_CLIENTE, controlador(Sesiones.cliente()).cuentaOrigen());
    }

    @Test
    public void elEmpleadoNoPuedePagarConQr() {
        PagoQrControlador c = controlador(Sesiones.empleado());

        assertEquals(PagoQrControlador.SOLO_CLIENTE, c.abrir(QR).getMensaje());
        assertEquals(0, repositorio.consultasQr);
    }

    @Test
    public void qr09_pagoExitoso_actualizaElSaldoConocidoDeLaSesion() {
        SesionServicio sesion = Sesiones.cliente();
        sesion.actualizarCuentaCliente(new ec.edu.monster.modelos.data.Cuenta(Sesiones.CUENTA_CLIENTE, "Ana",
                "USD", new BigDecimal("379.50"), "ACTIVO"));
        PagoQrControlador c = controlador(sesion);
        c.abrir(QR);

        c.pagar("12.50");

        assertNotNull(sesion.getCuentaCliente());
        assertEquals(new BigDecimal("367.00"), sesion.getCuentaCliente().getSaldo());
    }

    @Test
    public void qr10a12_rechazoDelServidor_muestraSuMensajeYLaSolicitudSigueAbierta() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);
        repositorio.respuestaPago = Resultado.error("Saldo insuficiente");

        Resultado<Pago> resultado = c.pagar("9999");

        assertEquals("Saldo insuficiente", resultado.getMensaje());
        assertFalse(c.getSolicitud().estaCerrada());
    }

    @Test
    public void sesionExpirada_limpiaLaSesion() {
        SesionServicio sesion = Sesiones.cliente();
        repositorio.respuestaQr = Resultado.sesionExpirada("Token inválido");

        assertTrue(controlador(sesion).abrir(QR).isSesionExpirada());
        assertFalse(sesion.estaAutenticado());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    public void comprobante_muestraElMensajeDelServidor_yElReintentoDiceQueYaFueRealizado() {
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);

        c.pagar("10");

        assertEquals("Pago realizado", c.getSolicitud().getMensajePago());
        assertEquals(PagoQrControlador.PAGO_REALIZADO, c.pagar("10").getMensaje());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    public void comprobante_sinMensajeDelServidor_usaElTextoDeExito() {
        repositorio.respuestaPago = Resultado.ok(RepositorioPagoQrFalso.pago(Pago.ESTADO_PAGADO), "");
        PagoQrControlador c = controlador(Sesiones.cliente());
        c.abrir(QR);

        c.pagar("10");

        assertEquals(PagoQrControlador.PAGO_EXITOSO, c.getSolicitud().getMensajePago());
    }

    // ---------- revisado y aprobado por Marcos Escobar: el pago con QR solo es para cuentas en USD ----------

    @Test
    public void clienteEnOtraMoneda_noAbreNiPaga() {
        PagoQrControlador c = controlador(Sesiones.clienteEn("EUR"));

        Resultado<?> abrir = c.abrir(QR);
        Resultado<?> pagar = c.pagar("10");

        assertTrue(c.bloqueadoPorMoneda());
        assertEquals("El pago con QR solo está disponible para cuentas en USD", abrir.getMensaje());
        assertEquals(PagoQrControlador.QR_SOLO_USD, pagar.getMensaje());
        assertEquals(0, repositorio.consultasQr);
    }

    @Test
    public void clienteEnUsdOMonedaDesconocida_noEstaBloqueado() {
        assertFalse(controlador(Sesiones.clienteEn("USD")).bloqueadoPorMoneda());
        assertFalse(controlador(Sesiones.cliente()).bloqueadoPorMoneda());
        assertTrue(controlador(Sesiones.clienteEn("USD")).abrir(QR).isExito());
        assertTrue(PagoQrControlador.bloquea("JPY"));
        assertFalse(PagoQrControlador.bloquea(null));
    }
}
