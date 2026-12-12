package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.servicios.SesionServicio;

/** Sesiones de prueba: el cliente inicia con la cuenta 00100001; el empleado no tiene cuenta. */
public final class Sesiones {

    public static final String CUENTA_CLIENTE = "00100001";

    private Sesiones() { }

    public static SesionServicio cliente() {
        SesionServicio sesion = new SesionServicio();
        sesion.iniciar(new Sesion("tok", Perfil.CLIENTE, "Ana Pérez", CUENTA_CLIENTE));
        return sesion;
    }

    public static SesionServicio empleado() {
        SesionServicio sesion = new SesionServicio();
        sesion.iniciar(new Sesion("tok", Perfil.EMPLEADO, "Empleado", null));
        return sesion;
    }

    public static SesionServicio sinSesion() {
        return new SesionServicio();
    }
}
