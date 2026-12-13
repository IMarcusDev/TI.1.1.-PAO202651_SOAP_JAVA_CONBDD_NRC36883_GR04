package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.AgenciaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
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
    private final ProveedorRutas rutas;

    public AgenciaControlador(AgenciaRepositorio repositorio, SesionServicio sesion) {
        this(repositorio, null, sesion);
    }

    // revisado y aprobado por Marcos Escobar: con las rutas de OSRM (ECUD8)
    public AgenciaControlador(AgenciaRepositorio repositorio, ProveedorRutas rutas, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
        this.rutas = rutas;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * ECUD7 pasos 6 y 8: con ubicación, de la más cercana a la más lejana; sin ella, por ciudad y
     * nombre. Después filtra por el texto buscado.
     */
    public List<AgenciaUbicada> ordenar(List<Agencia> agencias, Double latitud, Double longitud, String busqueda) {
        List<Agencia> validas = AgenciasLogica.validas(agencias);
        List<AgenciaUbicada> ordenadas = AgenciasLogica.coordenadasValidas(latitud, longitud)
                ? AgenciasLogica.ordenarPorDistancia(validas, latitud, longitud)
                : AgenciasLogica.ordenarPorCiudad(validas);
        return AgenciasLogica.filtrar(ordenadas, busqueda);
    }

    // revisado y aprobado por Marcos Escobar
    /** ECUD8: rutas desde el origen (ubicación o punto elegido) hasta la agencia. Fuera del hilo principal. */
    public Resultado<ResumenRutas> calcularRutas(Double latitud, Double longitud, Agencia destino) {
        if (!AgenciasLogica.coordenadasValidas(latitud, longitud)) {
            return Resultado.error(AgenciasLogica.COORDENADAS_INVALIDAS);
        }
        if (rutas == null) {
            return Resultado.error(AgenciasLogica.RUTA_NO_DISPONIBLE);
        }
        return rutas.calcular(latitud, longitud, destino);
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
