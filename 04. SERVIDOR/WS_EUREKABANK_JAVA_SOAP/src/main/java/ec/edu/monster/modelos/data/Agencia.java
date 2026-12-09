package ec.edu.monster.modelos.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Agencia del banco (tabla AGENCIAS) que se muestra en el mapa. estado es ACTIVA
 * o INACTIVA; empleadoRegistro y fechaRegistro son datos internos que el mapa
 * público no recibe.
 */
public record Agencia(
  int id,
  String codigo,
  String nombre,
  String direccion,
  String ciudad,
  String provincia,
  String telefono,
  String correo,
  BigDecimal latitud,
  BigDecimal longitud,
  String horario,
  String servicios,
  String estado,
  String empleadoRegistro,
  LocalDateTime fechaRegistro
) {
  public static final String ACTIVA = "ACTIVA";
  public static final String INACTIVA = "INACTIVA";
}
