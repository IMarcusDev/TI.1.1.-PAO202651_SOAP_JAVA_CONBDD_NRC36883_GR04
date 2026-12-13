package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.ConversionSoapRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

// revisado y aprobado por Marcos Escobar
/** ConversionWebService con un transporte falso: nunca se llama a Frankfurter desde el teléfono. */
public class ConversionSoapRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_SOAP/";

    private static ConversionSoapRepositorio repositorio(TransporteFalso transporte) {
        return new ConversionSoapRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void listarMonedas_leeCodigosYNombresSinToken() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("listarMonedas",
                "<estado>OK</estado><mensaje>Consulta de monedas exitosa</mensaje>"
                + "<monedas><codigo>EUR</codigo><nombre>Euro</nombre></monedas>"
                + "<monedas><codigo>JPY</codigo><nombre>Yen japonés</nombre></monedas>"));

        Resultado<List<Moneda>> resultado = repositorio(transporte).listarMonedas();

        assertTrue(resultado.isExito());
        assertEquals(2, resultado.getDatos().size());
        assertEquals("JPY (Yen japonés)", resultado.getDatos().get(1).getEtiqueta());
        assertEquals(URL_BASE + "ConversionWebService", transporte.ultimaUrl());
        assertFalse(transporte.ultimoSobre().contains("<token>"));
    }

    @Test
    public void convertirMonto_enviaLosParametrosYLeeLaConversion() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("convertirMonto",
                "<estado>OK</estado><mensaje>Conversión realizada correctamente</mensaje><importe>20.00</importe>"
                + "<monedaOrigen>USD</monedaOrigen><monedaDestino>EUR</monedaDestino><tasa>0.92404</tasa>"
                + "<importeConvertido>18.48</importeConvertido><fechaTasa>2026-12-12</fechaTasa>"
                + "<saldoRestante>480.00</saldoRestante><proveedor>Frankfurter</proveedor>"));

        Resultado<Conversion> resultado = repositorio(transporte)
                .convertirMonto("tok", "00100001", new BigDecimal("20.00"), "EUR");

        assertTrue(resultado.isExito());
        Conversion c = resultado.getDatos();
        assertEquals(new BigDecimal("18.48"), c.getImporteConvertido());
        assertEquals(new BigDecimal("0.92404"), c.getTasa());
        assertEquals("2026-12-12", c.getFechaTasa());
        assertEquals(new BigDecimal("480.00"), c.getSaldoRestante());
        assertEquals("Frankfurter", c.getProveedor());
        assertEquals("EUR", c.equivalente().getMoneda());
        assertTrue(transporte.ultimoSobre().contains("<ws:convertirMonto><token>tok</token><cuenta>00100001</cuenta>"
                + "<importe>20.00</importe><monedaDestino>EUR</monedaDestino></ws:convertirMonto>"));
    }

    @Test
    public void sinTasa_muestraElMensajeDelServidor() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("convertirMonto",
                "<estado>ERROR</estado><mensaje>No fue posible obtener el tipo de cambio, intente más tarde</mensaje>"));

        Resultado<Conversion> resultado = repositorio(transporte).convertirMonto("tok", "00100001", BigDecimal.TEN, "EUR");

        assertFalse(resultado.isExito());
        assertEquals("No fue posible obtener el tipo de cambio, intente más tarde", resultado.getMensaje());
    }

    @Test
    public void tokenInvalido_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(TransporteFalso.respuesta("convertirMonto",
                "<estado>ERROR</estado><mensaje>Token inválido o sesión expirada</mensaje>"));

        assertTrue(repositorio(transporte).convertirMonto("viejo", "00100001", BigDecimal.TEN, "EUR").isSesionExpirada());
    }

    @Test
    public void servidorCaido_noRompeLaPantalla() {
        Resultado<List<Moneda>> resultado = repositorio(TransporteFalso.lanza(new IOException("sin servidor"))).listarMonedas();

        assertFalse(resultado.isExito());
        assertFalse(resultado.getMensaje().isEmpty());
    }
}
