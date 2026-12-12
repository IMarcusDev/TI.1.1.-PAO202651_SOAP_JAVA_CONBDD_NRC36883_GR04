package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.List;

/** RF11-RF12 (decisión S10 de la web): el Empleado registra comercios; cada uno recibe su QR único. */
public class EstablecimientoControlador extends ControladorConSesion {

    public static final String SOLO_EMPLEADO = "Solo un empleado puede administrar los establecimientos";

    private final PagoQrRepositorio repositorio;

    public EstablecimientoControlador(PagoQrRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    public Resultado<List<Establecimiento>> listar() {
        Resultado<List<Establecimiento>> permiso = permisoEmpleado();
        return permiso != null ? permiso : revisarSesion(repositorio.listarEstablecimientos(getToken()));
    }

    public Resultado<Establecimiento> registrar(FormularioEstablecimiento f) {
        Resultado<Establecimiento> permiso = permisoEmpleado();
        if (permiso != null) {
            return permiso;
        }
        ErroresFormulario errores = f.validar();
        if (errores.hayErrores()) {
            return Resultado.error(errores.primero());
        }
        return revisarSesion(repositorio.registrarEstablecimiento(getToken(),
                ValidadorDatos.limpiar(f.nombre), ValidadorDatos.limpiar(f.ruc), ValidadorDatos.limpiar(f.direccion),
                ValidadorDatos.limpiar(f.telefono), ValidadorDatos.limpiar(f.correo),
                ValidadorDatos.limpiar(f.cuentaReceptora)));
    }

    private <T> Resultado<T> permisoEmpleado() {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        return esEmpleado() ? null : Resultado.error(SOLO_EMPLEADO);
    }
}
