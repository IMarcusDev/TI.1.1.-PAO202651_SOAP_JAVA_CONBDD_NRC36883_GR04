package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.PagoQrSoapRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

public class PagoQrSoapRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_SOAP/";
    private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";

    private static PagoQrSoapRepositorio repositorio(TransporteFalso transporte) {
        return new PagoQrSoapRepositorio(URL_BASE, transporte, () -> false);
    }

    private static final String PAGO_PAGADO = "<referencia>PQ-1</referencia><fecha>2026-12-10T10:00:00</fecha>"
            + "<comercio>Tienda Sol</comercio><ruc>1790000000001</ruc><cuentaOrigen>00100001</cuentaOrigen>"
            + "<importe>12.50</importe><moneda>USD</moneda><estadoPago>PAGADO</estadoPago>"
            + "<numeroMovimiento>42</numeroMovimiento><nuevoSaldo>367.00</nuevoSaldo>";

    @Test
    public void registrarEstablecimiento_enviaLosDatosYLeeElRegistro() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("registrarEstablecimiento",
                "<estado>OK</estado><mensaje>Establecimiento registrado</mensaje>"
                + "<establecimiento><idEstablecimiento>7</idEstablecimiento><nombre>Tienda Sol</nombre>"
                + "<ruc>1790000000001</ruc><estadoEstablecimiento>ACTIVO</estadoEstablecimiento>"
                + "<contenidoQr>" + QR + "</contenidoQr></establecimiento>"));

        Resultado<Establecimiento> resultado = repositorio(transporte).registrarEstablecimiento(
                "tok", "Tienda Sol", "1790000000001", "Calle 1", "022222222", "t@x.ec", "00100002");

        assertTrue(resultado.isExito());
        assertEquals("7", resultado.getDatos().getId());
        assertTrue(resultado.getDatos().estaActivo());
        assertEquals(QR, resultado.getDatos().getContenidoQr());
        assertTrue(transporte.ultimoSobre().contains("<cuentaReceptora>00100002</cuentaReceptora>"));
    }

    @Test
    public void listarEstablecimientos_leeCadaElemento() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("listarEstablecimientos",
                "<estado>OK</estado><mensaje>ok</mensaje>"
                + "<establecimientos><idEstablecimiento>1</idEstablecimiento><nombre>A</nombre>"
                + "<estadoEstablecimiento>ACTIVO</estadoEstablecimiento></establecimientos>"
                + "<establecimientos><idEstablecimiento>2</idEstablecimiento><nombre>B</nombre>"
                + "<estadoEstablecimiento>INACTIVO</estadoEstablecimiento></establecimientos>"));

        List<Establecimiento> lista = repositorio(transporte).listarEstablecimientos("tok").getDatos();

        assertEquals(2, lista.size());
        assertEquals("B", lista.get(1).getNombre());
        assertFalse(lista.get(1).estaActivo());
    }

    @Test
    public void consultarQr_devuelveElComercioAntesDeConfirmar() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("consultarQr",
                "<estado>OK</estado><mensaje>QR válido</mensaje>"
                + "<comercio><nombre>Tienda Sol</nombre><ruc>1790000000001</ruc>"
                + "<direccion>Calle 1</direccion><contenidoQr>" + QR + "</contenidoQr></comercio>"));

        Resultado<Comercio> resultado = repositorio(transporte).consultarQr("tok", QR);

        assertTrue(resultado.isExito());
        assertEquals("Tienda Sol", resultado.getDatos().getNombre());
        assertTrue(transporte.ultimoSobre().contains("<contenidoQr>" + QR + "</contenidoQr>"));
    }

    @Test
    public void consultarQr_inexistente_rechazaElCodigo() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("consultarQr",
                "<estado>ERROR</estado><mensaje>El código QR no existe</mensaje>"));

        Resultado<Comercio> resultado = repositorio(transporte).consultarQr("tok", QR);

        assertFalse(resultado.isExito());
        assertEquals("El código QR no existe", resultado.getMensaje());
    }

    @Test
    public void pagarQr_enviaElImporteExactoYLaClaveDeIdempotencia() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("pagarQr",
                "<estado>OK</estado><mensaje>Pago realizado</mensaje><pago>" + PAGO_PAGADO + "</pago>"));

        Resultado<Pago> resultado = repositorio(transporte).pagarQr("tok", QR, new BigDecimal("12.50"), "clave-1");

        assertTrue(resultado.isExito());
        Pago pago = resultado.getDatos();
        assertEquals("PQ-1", pago.getReferencia());
        assertEquals(new BigDecimal("12.50"), pago.getImporte());
        assertEquals(new BigDecimal("367.00"), pago.getNuevoSaldo());
        assertEquals("42", pago.getNumeroMovimiento());
        assertFalse(pago.estaAnulado());
        assertTrue(transporte.ultimoSobre().contains("<importe>12.50</importe>"));
        assertTrue(transporte.ultimoSobre().contains("<claveIdempotencia>clave-1</claveIdempotencia>"));
    }

    @Test
    public void pagarQr_saldoInsuficiente_muestraElMensajeDelServidor() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("pagarQr",
                "<estado>ERROR</estado><mensaje>Saldo insuficiente</mensaje>"));

        Resultado<Pago> resultado = repositorio(transporte).pagarQr("tok", QR, new BigDecimal("9999"), "clave-2");

        assertFalse(resultado.isExito());
        assertEquals("Saldo insuficiente", resultado.getMensaje());
    }

    @Test
    public void pagarQr_sinRed_noEnviaElPago() {
        TransporteFalso transporte = TransporteFalso.responde("");
        PagoQrSoapRepositorio sinRed = new PagoQrSoapRepositorio(URL_BASE, transporte, () -> true);

        assertFalse(sinRed.pagarQr("tok", QR, new BigDecimal("5"), "clave-3").isExito());
        assertEquals(0, transporte.peticiones());
    }

    @Test
    public void pagarQr_servidorCaido_noReintentaElCobro() {
        TransporteFalso transporte = TransporteFalso.lanza(new IOException("timeout"));

        assertFalse(repositorio(transporte).pagarQr("tok", QR, new BigDecimal("5"), "clave-4").isExito());
        assertEquals(1, transporte.peticiones());
    }

    @Test
    public void historialPagos_leeCadaPagoYSuEstadoDeAnulacion() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("historialPagos",
                "<estado>OK</estado><mensaje>ok</mensaje>"
                + "<pagos>" + PAGO_PAGADO + "</pagos>"
                + "<pagos><referencia>PQ-2</referencia><estadoPago>ANULADO</estadoPago>"
                + "<anuladoPor>empleado1</anuladoPor><motivoAnulacion>Error</motivoAnulacion></pagos>"));

        List<Pago> pagos = repositorio(transporte).historialPagos("tok", "00100001").getDatos();

        assertEquals(2, pagos.size());
        assertFalse(pagos.get(0).estaAnulado());
        assertTrue(pagos.get(1).estaAnulado());
        assertEquals("empleado1", pagos.get(1).getAnuladoPor());
    }

    @Test
    public void anularPago_devuelveElPagoAnulado() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("anularPago",
                "<estado>OK</estado><mensaje>Pago anulado</mensaje><pago><referencia>PQ-1</referencia>"
                + "<estadoPago>ANULADO</estadoPago><anuladoPor>empleado1</anuladoPor></pago>"));

        Resultado<Pago> resultado = repositorio(transporte).anularPago("tok", "PQ-1", "Error de cobro");

        assertTrue(resultado.isExito());
        assertTrue(resultado.getDatos().estaAnulado());
        assertTrue(transporte.ultimoSobre().contains("<motivo>Error de cobro</motivo>"));
    }
}
