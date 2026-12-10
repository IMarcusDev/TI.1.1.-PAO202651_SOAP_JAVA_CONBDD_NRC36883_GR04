package ec.edu.monster.modelos.data;

/** ConsultaCliente: datos del titular autenticado y su cuenta (RF02 / RF03 / RF04). Solo lectura. */
public class ConsultaCliente {
    private final String nombre;
    private final String apellido;
    private final String dni;
    private final String direccion;
    private final String estadoCliente;
    private final Cuenta cuenta;

    public ConsultaCliente(String nombre, String apellido, String dni, String direccion,
                           String estadoCliente, Cuenta cuenta) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.dni = dni;
        this.direccion = direccion;
        this.estadoCliente = estadoCliente;
        this.cuenta = cuenta;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getDni() {
        return dni;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getEstadoCliente() {
        return estadoCliente;
    }

    public Cuenta getCuenta() {
        return cuenta;
    }
}
