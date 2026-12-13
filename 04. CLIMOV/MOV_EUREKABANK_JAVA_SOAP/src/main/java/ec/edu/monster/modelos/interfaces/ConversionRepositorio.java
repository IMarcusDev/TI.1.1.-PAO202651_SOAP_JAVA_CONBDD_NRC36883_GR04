package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import java.math.BigDecimal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** ConversionWebService (RQF-010, RQF-011): la tasa la obtiene el servidor, nunca el teléfono. */
public interface ConversionRepositorio {
    Resultado<List<Moneda>> listarMonedas();

    Resultado<Conversion> convertirMonto(String token, String cuenta, BigDecimal importe, String monedaDestino);
}
