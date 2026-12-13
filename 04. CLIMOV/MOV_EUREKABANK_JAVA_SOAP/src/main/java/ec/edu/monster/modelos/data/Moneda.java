package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/** Moneda de destino que ofrece el servidor (listarMonedas): código ISO y nombre. */
public class Moneda {
    private final String codigo;
    private final String nombre;

    public Moneda(String codigo, String nombre) {
        this.codigo = codigo;
        this.nombre = nombre;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    /** Texto del selector: el código con el nombre entre paréntesis, por ejemplo "EUR (Euro)". */
    public String getEtiqueta() {
        return nombre == null || nombre.isEmpty() ? codigo : codigo + " (" + nombre + ")";
    }

    @Override
    public String toString() {
        return getEtiqueta();
    }
}
