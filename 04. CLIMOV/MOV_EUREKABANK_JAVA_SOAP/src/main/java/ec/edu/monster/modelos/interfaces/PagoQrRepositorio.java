package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import java.math.BigDecimal;
import java.util.List;

public interface PagoQrRepositorio {
    Resultado<Establecimiento> registrarEstablecimiento(String token, String nombre, String ruc,
                                                        String direccion, String telefono, String correo,
                                                        String cuentaReceptora);

    Resultado<List<Establecimiento>> listarEstablecimientos(String token);

    Resultado<Comercio> consultarQr(String token, String contenidoQr);

    /** claveIdempotencia: generada una vez por solicitud de pago (S5/S23); el servidor la usa contra dobles pagos. */
    Resultado<Pago> pagarQr(String token, String contenidoQr, BigDecimal importe, String claveIdempotencia);

    Resultado<Pago> consultarPago(String token, String referencia);

    Resultado<List<Pago>> historialPagos(String token, String cuenta);

    Resultado<Pago> anularPago(String token, String referencia, String motivo);
}
