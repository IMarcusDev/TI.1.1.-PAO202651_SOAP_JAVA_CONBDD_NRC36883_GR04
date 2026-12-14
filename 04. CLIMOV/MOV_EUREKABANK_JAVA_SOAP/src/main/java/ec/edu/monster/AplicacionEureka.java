package ec.edu.monster;

import android.app.Application;
import android.content.Context;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.controlador.EstablecimientoControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.MovimientosControlador;
import ec.edu.monster.controlador.OperacionControlador;
import ec.edu.monster.controlador.PagoQrControlador;
import ec.edu.monster.controlador.PagosControlador;
import ec.edu.monster.integracion.ClienteHttpUrlConnection;
import ec.edu.monster.integracion.OsrmProveedor;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import ec.edu.monster.modelos.interfaces.MovimientoRepositorio;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.repositorios.AgenciaSoapRepositorio;
import ec.edu.monster.modelos.repositorios.ClienteSoapRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionSoapRepositorio;
import ec.edu.monster.modelos.repositorios.LoginSoapRepositorio;
import ec.edu.monster.modelos.repositorios.MovimientoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.PagoQrSoapRepositorio;
import ec.edu.monster.modelos.soap.SoapTransporte;
import ec.edu.monster.servicios.EjecutorTareas;
import ec.edu.monster.servicios.RedAndroid;
import ec.edu.monster.servicios.SesionServicio;
import java.util.concurrent.Executors;

public class AplicacionEureka extends Application {

    private SesionServicio sesion;
    private LoginRepositorio loginRepositorio;
    private MovimientoRepositorio movimientoRepositorio;
    private ClienteRepositorio clienteRepositorio;
    private PagoQrRepositorio pagoQrRepositorio;
    private AgenciaRepositorio agenciaRepositorio;
    private ConversionRepositorio conversionRepositorio;
    private ProveedorRutas rutas;
    private EjecutorTareas tareas;

    public static AplicacionEureka de(Context contexto) {
        return (AplicacionEureka) contexto.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();

        sesion = new SesionServicio();

        SoapTransporte transporte = new SoapTransporte();
        VerificadorRed red = new RedAndroid(this);
        loginRepositorio = new LoginSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        movimientoRepositorio = new MovimientoSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        clienteRepositorio = new ClienteSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        pagoQrRepositorio = new PagoQrSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        agenciaRepositorio = new AgenciaSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        // revisado y aprobado por Marcos Escobar: la tasa la obtiene el servidor (RQF-010), no el teléfono
        conversionRepositorio = new ConversionSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        // revisado y aprobado por Marcos Escobar: OSRM desde el teléfono (ECUD8) con un User-Agent propio
        rutas = new OsrmProveedor(new ClienteHttpUrlConnection(SoapConfig.AGENTE_USUARIO));

        tareas = new EjecutorTareas(Executors.newCachedThreadPool());
    }

    public EjecutorTareas getTareas() {
        return tareas;
    }

    public LoginControlador crearLoginControlador() {
        return new LoginControlador(loginRepositorio, sesion);
    }

    public MovimientosControlador crearMovimientosControlador() {
        return new MovimientosControlador(movimientoRepositorio, sesion);
    }

    // revisado y aprobado por Marcos Escobar: la cotización va por MovimientoWebService
    public OperacionControlador crearOperacionControlador() {
        return new OperacionControlador(movimientoRepositorio, sesion);
    }

    public ClienteControlador crearClienteControlador() {
        return new ClienteControlador(clienteRepositorio, sesion);
    }

    public ConversionControlador crearConversionControlador() {
        return new ConversionControlador(conversionRepositorio, sesion);
    }

    public AgenciaControlador crearAgenciaControlador() {
        return new AgenciaControlador(agenciaRepositorio, rutas, sesion);
    }

    public EstablecimientoControlador crearEstablecimientoControlador() {
        return new EstablecimientoControlador(pagoQrRepositorio, sesion);
    }

    public PagoQrControlador crearPagoQrControlador() {
        return new PagoQrControlador(pagoQrRepositorio, sesion);
    }

    public PagosControlador crearPagosControlador() {
        return new PagosControlador(pagoQrRepositorio, sesion);
    }
}
