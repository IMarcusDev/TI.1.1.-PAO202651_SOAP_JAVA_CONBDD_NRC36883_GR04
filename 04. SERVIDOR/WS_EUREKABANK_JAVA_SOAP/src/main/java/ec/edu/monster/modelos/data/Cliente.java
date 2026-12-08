package ec.edu.monster.modelos.data;

/**
 * Datos personales del titular de una cuenta (tabla USUARIOS).
 * El id es el mismo número de su cuenta.
 */
public record Cliente(
  String id,
  String nombre,
  String apellido,
  String dni,
  String direccion,
  String estado
) {
}
