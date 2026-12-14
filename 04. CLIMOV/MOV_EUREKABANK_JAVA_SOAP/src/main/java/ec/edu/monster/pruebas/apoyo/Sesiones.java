package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;

/** Sesiones de prueba: el cliente inicia con la cuenta 00100001; el empleado no tiene cuenta. */
public final class Sesiones {

    public static final String CUENTA_CLIENTE = "00100001";

    private Sesiones() { }

    public static SesionServicio cliente() {
        SesionServicio sesion = new SesionServicio();
        sesion.iniciar(new Sesion("tok", Perfil.CLIENTE, "Ana Pérez", CUENTA_CLIENTE));
        return sesion;
    }

    // revisado y aprobado por Marcos Escobar
    /** Cliente cuya cuenta ya se consultó y está en la moneda indicada (USD, EUR, JPY o RUB). */
    public static SesionServicio clienteEn(String moneda) {
        SesionServicio sesion = cliente();
        sesion.actualizarCuentaCliente(new Cuenta(CUENTA_CLIENTE, "Ana Pérez", moneda, new BigDecimal("500.00"), "ACTIVO"));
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
