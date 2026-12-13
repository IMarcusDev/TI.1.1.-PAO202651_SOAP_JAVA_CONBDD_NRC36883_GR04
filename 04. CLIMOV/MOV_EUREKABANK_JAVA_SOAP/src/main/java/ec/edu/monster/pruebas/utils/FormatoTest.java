package ec.edu.monster.pruebas.utils;

import static org.junit.Assert.assertEquals;

import ec.edu.monster.modelos.data.Equivalente;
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
        assertEquals("1.747,42 JPY (tasa 161,35 al 11/12/2026)", Formato.equivalente(
                new Equivalente("JPY", new BigDecimal("1747.42"), new BigDecimal("161.350000"), "2026-12-11")));
        assertEquals("", Formato.equivalente(null));
        assertEquals("100", Formato.tasa(new BigDecimal("1.0E+2")));
    }
}
