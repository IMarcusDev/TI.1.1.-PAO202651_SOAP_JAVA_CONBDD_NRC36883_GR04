package ec.edu.monster.modelos.data;

/**
 * Resultado de pagar o anular: el pago, el saldo de la cuenta del cliente después
 * de la operación y si la respuesta repite un pago ya registrado con la misma
 * clave de idempotencia (en ese caso no se volvió a debitar).
 */
public record PagoRealizado(Pago pago, double nuevoSaldo, boolean repetido) {
}
