package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Comprobante;
import ec.edu.monster.modelos.data.ConsultaMovimientos;
import ec.edu.monster.modelos.data.Cotizacion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.SolicitudOperacion;
import java.math.BigDecimal;

public interface MovimientoRepositorio {
    Resultado<ConsultaMovimientos> consultarMovimientos(String token, String cuenta);

    Resultado<Comprobante> registrar(String token, SolicitudOperacion solicitud);

    // revisado y aprobado por Marcos Escobar
    /** ECUD3 FA11: cotiza la transferencia antes de confirmarla (no registra nada). */
    Resultado<Cotizacion> cotizarTransferencia(String token, String cuentaOrigen, String cuentaDestino,
                                               BigDecimal importe);
}
