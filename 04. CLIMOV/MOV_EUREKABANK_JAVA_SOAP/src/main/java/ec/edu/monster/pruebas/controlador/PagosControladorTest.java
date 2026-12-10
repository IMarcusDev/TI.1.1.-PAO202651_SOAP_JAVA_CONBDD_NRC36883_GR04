package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.PagosControlador;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.pruebas.apoyo.RepositorioPagoQrFalso;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import org.junit.Test;

public class PagosControladorTest {

    private final RepositorioPagoQrFalso repositorio = new RepositorioPagoQrFalso();

    @Test
    public void cliente_consultaSiempreLosPagosDeSuCuenta() {
        PagosControlador c = new PagosControlador(repositorio, Sesiones.cliente());

        assertTrue(c.historial("99999999").isExito());

        assertEquals(Sesiones.CUENTA_CLIENTE, repositorio.cuentasHistorial.get(0));
    }

    @Test
    public void empleado_debeEscribirUnaCuentaValida() {
        PagosControlador c = new PagosControlador(repositorio, Sesiones.empleado());

        assertFalse(c.historial("123").isExito());
        assertTrue(repositorio.cuentasHistorial.isEmpty());
        assertTrue(c.historial("00100002").isExito());
        assertEquals("00100002", repositorio.cuentasHistorial.get(0));
    }

    @Test
    public void rf21_soloElEmpleadoAnula_yConMotivo() {
        Pago pagado = RepositorioPagoQrFalso.pago(Pago.ESTADO_PAGADO);
        PagosControlador cliente = new PagosControlador(repositorio, Sesiones.cliente());
        PagosControlador empleado = new PagosControlador(repositorio, Sesiones.empleado());

        assertFalse(cliente.puedeAnular(pagado));
        assertEquals(PagosControlador.SOLO_EMPLEADO_ANULA, cliente.anular(pagado, "x").getMensaje());
        assertEquals(PagosControlador.MOTIVO_VACIO, empleado.anular(pagado, "  ").getMensaje());
        assertTrue(repositorio.motivos.isEmpty());

        assertTrue(empleado.anular(pagado, " Cobro duplicado ").getDatos().estaAnulado());
        assertEquals("Cobro duplicado", repositorio.motivos.get(0));
    }

    @Test
    public void rf21_unPagoAnuladoNoSeAnulaDeNuevo() {
        Pago anulado = RepositorioPagoQrFalso.pago(Pago.ESTADO_ANULADO);
        PagosControlador empleado = new PagosControlador(repositorio, Sesiones.empleado());

        assertFalse(empleado.puedeAnular(anulado));
        assertEquals(PagosControlador.YA_ANULADO, empleado.anular(anulado, "motivo").getMensaje());
        assertTrue(repositorio.motivos.isEmpty());
    }
}
