package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.util.Date;

public class Comprobante {
    private final SolicitudOperacion solicitud;
    private final String numeroMovimiento;
    private final BigDecimal nuevoSaldo;
    private final Date fecha;
    private final Equivalente equivalente;

    public Comprobante(SolicitudOperacion solicitud, String numeroMovimiento, BigDecimal nuevoSaldo, Date fecha) {
        this(solicitud, numeroMovimiento, nuevoSaldo, fecha, null);
    }

    // revisado y aprobado por Marcos Escobar: con lo acreditado en una transferencia entre monedas
    public Comprobante(SolicitudOperacion solicitud, String numeroMovimiento, BigDecimal nuevoSaldo, Date fecha,
                       Equivalente equivalente) {
        this.solicitud = solicitud;
        this.numeroMovimiento = numeroMovimiento;
        this.nuevoSaldo = nuevoSaldo;
        this.fecha = fecha;
        this.equivalente = equivalente;
    }

    public SolicitudOperacion getSolicitud() {
        return solicitud;
    }

    public String getNumeroMovimiento() {
        return numeroMovimiento;
    }

    /** Nuevo saldo de la cuenta, o de la cuenta de origen en una transferencia. */
    public BigDecimal getNuevoSaldo() {
        return nuevoSaldo;
    }

    public Date getFecha() {
        return fecha;
    }

    // revisado y aprobado por Marcos Escobar
    /** Importe acreditado en la moneda del destino con la tasa, o null si la transferencia no tuvo conversión. */
    public Equivalente getEquivalente() {
        return equivalente;
    }

    // revisado y aprobado por Marcos Escobar
    /** Moneda de la cuenta (de origen): la del importe debitado y la del nuevo saldo; null si no se conoce. */
    public String getMoneda() {
        return solicitud.getMoneda();
    }
}
