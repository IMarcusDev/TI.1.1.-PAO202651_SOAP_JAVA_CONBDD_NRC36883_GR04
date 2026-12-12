package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Parte 3: el mapa es público (sin sesión, S19 de la web); registrar, listar todas y cambiar el
 * estado son del Empleado (S18). El servidor vuelve a validar todo y a revisar el rol.
 */
public class AgenciaControlador extends ControladorConSesion {

    public static final String SOLO_EMPLEADO = "Solo un empleado puede administrar las agencias";
    private static final Logger LOG = Logger.getLogger(AgenciaControlador.class.getName());

    private final AgenciaRepositorio repositorio;

    public AgenciaControlador(AgenciaRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    /** Agencias activas para el mapa, sin las de coordenadas inválidas (MAP12: se excluyen y se registra el código). */
    public Resultado<List<Agencia>> listarParaMapa() {
        Resultado<List<Agencia>> resultado = repositorio.listarAgenciasActivas();
        if (!resultado.isExito()) {
            return resultado;
        }
        List<Agencia> validas = new ArrayList<>();
        for (Agencia agencia : resultado.getDatos()) {
            if (agencia.tieneCoordenadasValidas()) {
                validas.add(agencia);
            } else {
                LOG.warning("Agencia " + agencia.getCodigo() + " excluida del mapa: coordenadas inválidas");
            }
        }
        return Resultado.ok(validas, resultado.getMensaje());
    }

    public Resultado<List<Agencia>> listarTodas() {
        Resultado<List<Agencia>> permiso = permisoEmpleado();
        return permiso != null ? permiso : revisarSesion(repositorio.listarAgencias(getToken()));
    }

    /** El formulario ya debe venir validado sin errores. */
    public Resultado<Agencia> registrar(FormularioAgencia formulario) {
        Resultado<Agencia> permiso = permisoEmpleado();
        if (permiso != null) {
            return permiso;
        }
        ErroresFormulario errores = formulario.validar();
        if (errores.hayErrores()) {
            return Resultado.error(errores.primero());
        }
        return revisarSesion(repositorio.registrarAgencia(getToken(), formulario.aAgencia()));
    }

    /** Alterna ACTIVA <-> INACTIVA. */
    public Resultado<Agencia> cambiarEstado(Agencia agencia) {
        Resultado<Agencia> permiso = permisoEmpleado();
        if (permiso != null) {
            return permiso;
        }
        return revisarSesion(repositorio.cambiarEstadoAgencia(getToken(), agencia.getCodigo(), estadoOpuesto(agencia)));
    }

    public static String estadoOpuesto(Agencia agencia) {
        return Agencia.ESTADO_ACTIVA.equals(agencia.getEstado()) ? "INACTIVA" : Agencia.ESTADO_ACTIVA;
    }

    private <T> Resultado<T> permisoEmpleado() {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        return esEmpleado() ? null : Resultado.error(SOLO_EMPLEADO);
    }
}
