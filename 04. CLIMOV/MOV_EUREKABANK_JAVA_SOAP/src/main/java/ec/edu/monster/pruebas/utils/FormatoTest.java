package ec.edu.monster.pruebas.utils;

import static org.junit.Assert.assertEquals;

import ec.edu.monster.modelos.data.Equivalente;
import ec.edu.monster.modelos.data.Movimiento;
import ec.edu.monster.utils.Formato;
import java.math.BigDecimal;
import org.junit.Test;

public class FormatoTest {

    @Test
    public void importe_conDosDecimalesYMoneda() {
        assertEquals("1.250,50 USD", Formato.importe(new BigDecimal("1250.5"), "USD"));
        assertEquals("0,00", Formato.importe(BigDecimal.ZERO));
        assertEquals(Formato.SIN_DATO, Formato.importe(null, "USD"));
    }

    @Test
    public void fecha_delServidorSeMuestraComoDiaMesAnioHoraMinuto() {
        assertEquals("31/10/2026 16:40", Formato.fecha("2026-10-31T16:40:12.345-05:00"));
        assertEquals("31/10/2026 16:40", Formato.fecha("2026-10-31 16:40:12"));
        assertEquals("31/10/2026", Formato.fecha("2026-10-31"));
        assertEquals("31/10/2026 16:40", Formato.fecha("31/10/2026 16:40"));
        assertEquals(Formato.SIN_DATO, Formato.fecha(""));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    public void equivalente_conImporteMonedaTasaYFecha() {
        assertEquals("18,48 EUR (tasa 0,92404 al 12/12/2026)", Formato.equivalente(
                new Equivalente("EUR", new BigDecimal("18.48"), new BigDecimal("0.92404"), "2026-12-12")));
        // revisado y aprobado por Marcos Escobar: JPY sin decimales
        assertEquals("1.747 JPY (tasa 161,35 al 11/12/2026)", Formato.equivalente(
                new Equivalente("JPY", new BigDecimal("1747.42"), new BigDecimal("161.350000"), "2026-12-11")));
        assertEquals("", Formato.equivalente(null));
        assertEquals("100", Formato.tasa(new BigDecimal("1.0E+2")));
    }

    // ---------- revisado y aprobado por Marcos Escobar: cuentas multimoneda ----------

    @Test
    public void importe_enJpySinDecimales_yEnLasDemasConDos() {
        assertEquals("30.000 JPY", Formato.importe(new BigDecimal("30000.00"), "jpy"));
        assertEquals("1.748 JPY", Formato.importe(new BigDecimal("1747.5"), "JPY"));
        assertEquals("15.000,00 RUB", Formato.importe(new BigDecimal("15000"), "RUB"));
        assertEquals("267,25 EUR", Formato.importe(new BigDecimal("267.25"), " EUR "));
        assertEquals("30.000", Formato.monto(new BigDecimal("30000"), "JPY"));
        assertEquals("1.250,50", Formato.monto(new BigDecimal("1250.5"), null));
    }

    @Test
    public void contraparte_deUnaTransferenciaEntreMonedas() {
        Movimiento recibido = new Movimiento("9", "2026-12-12T10:00:00", "Transferencia", "INGRESO",
                new BigDecimal("17.25"), "00200004",
                new Equivalente("EUR", new BigDecimal("17.25"), new BigDecimal("0.8625"), "2026-12-11"),
                new BigDecimal("20.00"), "USD");
        Movimiento enYenes = new Movimiento("10", "", "Transferencia", "SALIDA", new BigDecimal("10.55"), "00200002",
                new Equivalente("JPY", new BigDecimal("1840"), new BigDecimal("174.4"), ""), new BigDecimal("10.55"), "EUR");
        Movimiento mismaMoneda = new Movimiento("11", "", "Transferencia", "SALIDA", new BigDecimal("5"), "00100002");

        assertEquals("Enviado 20,00 USD → recibido 17,25 EUR, tasa 0,8625 al 11/12/2026", Formato.contraparte(recibido));
        assertEquals("Enviado 10,55 EUR → recibido 1.840 JPY, tasa 174,4", Formato.contraparte(enYenes));
        assertEquals("", Formato.contraparte(mismaMoneda));
        assertEquals("", Formato.contraparte(null));
    }
}
