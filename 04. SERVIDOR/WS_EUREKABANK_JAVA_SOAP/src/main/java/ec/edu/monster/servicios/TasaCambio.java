package ec.edu.monster.servicios;

import java.math.BigDecimal;
import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
// Tasa de la moneda de origen a la de destino, con la fecha que informa el proveedor
// (mantenimiento multimoneda: antes era siempre desde USD).
public record TasaCambio(String origen, String destino, BigDecimal tasa, LocalDate fecha, String proveedor) {
}
