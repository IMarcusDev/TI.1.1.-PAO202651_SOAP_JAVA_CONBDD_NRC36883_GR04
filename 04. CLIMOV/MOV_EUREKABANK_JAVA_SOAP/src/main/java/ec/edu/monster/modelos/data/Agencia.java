package ec.edu.monster.modelos.data;

import java.math.BigDecimal;

/**
 * Agencia EurekaBank (RF16-RF18 de Parte 3). Las públicas no traen estado ni fecha de registro;
 * esos campos solo llegan a la consulta del Empleado.
 */
public class Agencia {
    public static final String ESTADO_ACTIVA = "ACTIVA";

    private final String codigo;
    private final String nombre;
    private final String direccion;
    private final String ciudad;
    private final String provincia;
    private final String telefono;
    private final String correo;
    private final String horario;
    private final String servicios;
    private final BigDecimal latitud;
    private final BigDecimal longitud;
    private final String estado;

    public Agencia(String codigo, String nombre, String direccion, String ciudad, String provincia,
                   String telefono, String correo, String horario, String servicios,
                   BigDecimal latitud, BigDecimal longitud, String estado) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.telefono = telefono;
        this.correo = correo;
        this.horario = horario;
        this.servicios = servicios;
        this.latitud = latitud;
        this.longitud = longitud;
        this.estado = estado;
    }

    /**
     * Misma regla que el servidor y el mapa web: no nulas, dentro de rango y no ambas 0.
     * Una agencia inválida se excluye del mapa (MAP12).
     */
    public boolean tieneCoordenadasValidas() {
        return latitud != null && longitud != null
                && latitud.abs().compareTo(BigDecimal.valueOf(90)) <= 0
                && longitud.abs().compareTo(BigDecimal.valueOf(180)) <= 0
                && !(latitud.signum() == 0 && longitud.signum() == 0);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public String getHorario() {
        return horario;
    }

    public String getServicios() {
        return servicios;
    }

    public BigDecimal getLatitud() {
        return latitud;
    }

    public BigDecimal getLongitud() {
        return longitud;
    }

    public String getEstado() {
        return estado;
    }
}
