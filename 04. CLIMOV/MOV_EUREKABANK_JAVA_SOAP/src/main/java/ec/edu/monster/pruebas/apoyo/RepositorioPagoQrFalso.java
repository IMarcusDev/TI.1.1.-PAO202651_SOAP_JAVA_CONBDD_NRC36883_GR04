package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** PagoQrRepositorio en memoria: recuerda cada llamada y responde lo que se le indique. */
public class RepositorioPagoQrFalso implements PagoQrRepositorio {

    public final List<String> claves = new ArrayList<>();
    public final List<BigDecimal> importes = new ArrayList<>();
    public final List<String> cuentasHistorial = new ArrayList<>();
    public final List<String> motivos = new ArrayList<>();
    public int consultasQr;
    public int registros;
    public Resultado<Comercio> respuestaQr = Resultado.ok(new Comercio("Tienda Sol", "1790000000001", "Calle 1", ""), "ok");
    public Resultado<Pago> respuestaPago;

    public static Pago pago(String estado) {
        return new Pago("PQ-1", "2026-12-10T10:00:00", "Tienda Sol", "1790000000001", Sesiones.CUENTA_CLIENTE,
                new BigDecimal("12.50"), "USD", estado, "42", new BigDecimal("367.00"), "", "", "");
    }

    @Override
    public Resultado<Establecimiento> registrarEstablecimiento(String token, String nombre, String ruc, String direccion,
                                                               String telefono, String correo, String cuentaReceptora) {
        registros++;
        return Resultado.ok(new Establecimiento("1", nombre, ruc, direccion, telefono, correo, cuentaReceptora,
                "ACTIVO", "", "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0"), "Registrado");
    }

    @Override
    public Resultado<List<Establecimiento>> listarEstablecimientos(String token) {
        return Resultado.ok(Collections.emptyList(), "ok");
    }

    @Override
    public Resultado<Comercio> consultarQr(String token, String contenidoQr) {
        consultasQr++;
        return respuestaQr;
    }

    @Override
    public Resultado<Pago> pagarQr(String token, String contenidoQr, BigDecimal importe, String claveIdempotencia) {
        claves.add(claveIdempotencia);
        importes.add(importe);
        return respuestaPago != null ? respuestaPago : Resultado.ok(pago(Pago.ESTADO_PAGADO), "Pago realizado");
    }

    @Override
    public Resultado<Pago> consultarPago(String token, String referencia) {
        return Resultado.ok(pago(Pago.ESTADO_PAGADO), "ok");
    }

    @Override
    public Resultado<List<Pago>> historialPagos(String token, String cuenta) {
        cuentasHistorial.add(cuenta);
        return Resultado.ok(Collections.singletonList(pago(Pago.ESTADO_PAGADO)), "ok");
    }

    @Override
    public Resultado<Pago> anularPago(String token, String referencia, String motivo) {
        motivos.add(motivo);
        return Resultado.ok(pago(Pago.ESTADO_ANULADO), "Pago anulado");
    }
}
