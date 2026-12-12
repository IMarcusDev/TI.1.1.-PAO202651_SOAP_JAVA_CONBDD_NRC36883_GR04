package ec.edu.monster.servicios;

import java.math.BigDecimal;
import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
// Tasa de USD a la moneda, con la fecha que informa el proveedor.
public record TasaCambio(String moneda, BigDecimal tasa, LocalDate fecha, String proveedor) {
}
