package ec.edu.monster.modelos.data;

/** Comercio que recibe pagos QR (RF11-RF12). El contenido del QR es el token opaco, sin datos bancarios. */
public class Establecimiento {
    public static final String ESTADO_ACTIVO = "ACTIVO";

    private final String id;
    private final String nombre;
    private final String ruc;
    private final String direccion;
    private final String telefono;
    private final String correo;
    private final String cuentaReceptora;
    private final String estado;
    private final String fechaRegistro;
    private final String contenidoQr;

    public Establecimiento(String id, String nombre, String ruc, String direccion, String telefono,
                           String correo, String cuentaReceptora, String estado, String fechaRegistro,
                           String contenidoQr) {
        this.id = id;
        this.nombre = nombre;
        this.ruc = ruc;
        this.direccion = direccion;
        this.telefono = telefono;
        this.correo = correo;
        this.cuentaReceptora = cuentaReceptora;
        this.estado = estado;
        this.fechaRegistro = fechaRegistro;
        this.contenidoQr = contenidoQr;
    }

    public boolean estaActivo() {
        return ESTADO_ACTIVO.equals(estado);
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getRuc() {
        return ruc;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public String getCuentaReceptora() {
        return cuentaReceptora;
    }

    public String getEstado() {
        return estado;
    }

    public String getFechaRegistro() {
        return fechaRegistro;
    }

    public String getContenidoQr() {
        return contenidoQr;
    }
}
