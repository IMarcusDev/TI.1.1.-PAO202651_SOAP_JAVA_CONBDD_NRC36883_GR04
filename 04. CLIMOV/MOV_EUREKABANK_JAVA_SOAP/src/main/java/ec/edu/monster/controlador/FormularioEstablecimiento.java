package ec.edu.monster.controlador;

import java.util.regex.Pattern;

/** Datos del formulario "Registrar establecimiento" (RF11) con las reglas de EstablecimientoForm de la web. */
public class FormularioEstablecimiento {

    private static final Pattern RUC = Pattern.compile("\\d{13}");
    static final int MAX_CUENTA = 30;

    public String nombre;
    public String ruc;
    public String direccion;
    public String telefono;
    public String correo;
    public String cuentaReceptora;

    public ErroresFormulario validar() {
        ErroresFormulario errores = new ErroresFormulario();
        errores.requerido("nombre", nombre, "Ingrese el nombre del establecimiento", 120,
                "El nombre debe tener como máximo 120 caracteres");
        if (errores.requerido("ruc", ruc, "Ingrese el RUC", 13, "El RUC debe tener 13 dígitos")
                && !RUC.matcher(ValidadorDatos.limpiar(ruc)).matches()) {
            errores.agregar("ruc", "El RUC debe tener 13 dígitos");
        }
        errores.requerido("direccion", direccion, "Ingrese la dirección", 200,
                "La dirección debe tener como máximo 200 caracteres");
        errores.opcional("telefono", telefono, 20, "El teléfono debe tener como máximo 20 caracteres");
        errores.correo("correo", correo);
        errores.requerido("cuentaReceptora", cuentaReceptora, "Ingrese la cuenta receptora", MAX_CUENTA,
                "La cuenta debe tener como máximo 30 caracteres");
        return errores;
    }
}
