package ec.edu.monster.modelos.data;

/** Datos del comercio que muestra consultarQr antes de confirmar el importe (RF14, S11). */
public class Comercio {
    private final String nombre;
    private final String ruc;
    private final String direccion;
    private final String contenidoQr;

    public Comercio(String nombre, String ruc, String direccion, String contenidoQr) {
        this.nombre = nombre;
        this.ruc = ruc;
        this.direccion = direccion;
        this.contenidoQr = contenidoQr;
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

    public String getContenidoQr() {
        return contenidoQr;
    }
}
