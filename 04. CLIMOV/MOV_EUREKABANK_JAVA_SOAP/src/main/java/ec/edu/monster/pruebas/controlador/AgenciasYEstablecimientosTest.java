package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.ErroresFormulario;
import ec.edu.monster.controlador.EstablecimientoControlador;
import ec.edu.monster.controlador.FormularioAgencia;
import ec.edu.monster.controlador.FormularioEstablecimiento;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.pruebas.apoyo.RepositorioPagoQrFalso;
import ec.edu.monster.pruebas.apoyo.Sesiones;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class AgenciasYEstablecimientosTest {

    private static Agencia agencia(String codigo, String lat, String lon, String estado) {
        return new Agencia(codigo, "Agencia " + codigo, "Dir", "Quito", "Pichincha", "", "", "", "",
                lat == null ? null : new BigDecimal(lat), lon == null ? null : new BigDecimal(lon), estado);
    }

    /** Repositorio de agencias que recuerda el estado pedido y cuántas veces se registró. */
    private static final class RepositorioAgenciasFalso implements AgenciaRepositorio {
        final List<String> estados = new ArrayList<>();
        int registros;

        @Override
        public Resultado<List<Agencia>> listarAgenciasActivas() {
            return Resultado.ok(Arrays.asList(agencia("AGE001", "-0.220164", "-78.512327", null),
                    agencia("AGE098", "0", "0", null), agencia("AGE099", null, null, null),
                    agencia("AGE097", "95", "-78.5", null)), "ok");
        }

        @Override
        public Resultado<List<Agencia>> listarAgencias(String token) {
            return Resultado.ok(new ArrayList<>(), "ok");
        }

        @Override
        public Resultado<Agencia> registrarAgencia(String token, Agencia agencia) {
            registros++;
            return Resultado.ok(agencia, "Agencia registrada");
        }

        @Override
        public Resultado<Agencia> cambiarEstadoAgencia(String token, String codigo, String estado) {
            estados.add(estado);
            return Resultado.ok(agencia(codigo, "1", "1", estado), "ok");
        }
    }

    private static FormularioAgencia formularioValido() {
        FormularioAgencia f = new FormularioAgencia();
        f.codigo = " age010 ";
        f.nombre = "Agencia Sur";
        f.direccion = "Av. Maldonado";
        f.ciudad = "Quito";
        f.provincia = "Pichincha";
        f.latitud = "-0,2851";
        f.longitud = "-78.5432100";
        return f;
    }

    @Test
    public void map02_map12_elMapaSinSesionRecibeSoloAgenciasConCoordenadasValidas() {
        Resultado<List<Agencia>> r = new AgenciaControlador(new RepositorioAgenciasFalso(), Sesiones.sinSesion())
                .listarParaMapa();

        assertTrue(r.isExito());
        assertEquals(1, r.getDatos().size());
        assertEquals("AGE001", r.getDatos().get(0).getCodigo());
    }

    @Test
    public void map03_formularioValido_seRegistraConElCodigoEnMayusculas() {
        RepositorioAgenciasFalso repo = new RepositorioAgenciasFalso();
        FormularioAgencia f = formularioValido();

        assertFalse(f.validar().hayErrores());
        Resultado<Agencia> r = new AgenciaControlador(repo, Sesiones.empleado()).registrar(f);

        assertTrue(r.isExito());
        assertEquals("AGE010", r.getDatos().getCodigo());
        assertEquals(new BigDecimal("-0.2851"), r.getDatos().getLatitud());
    }

    @Test
    public void formularioAgencia_reglasDeLaWeb() {
        FormularioAgencia f = formularioValido();
        f.codigo = "AG10";
        f.latitud = "91";
        f.longitud = "-78.12345678";
        f.correo = "sin-arroba";
        ErroresFormulario e = f.validar();

        assertTrue(e.de("codigo").startsWith("El código de agencia debe tener el formato AGE"));
        assertEquals("La latitud debe estar entre -90 y 90", e.de("latitud"));
        assertEquals("La longitud admite como máximo 7 decimales", e.de("longitud"));
        assertEquals("El correo electrónico no es válido", e.de("correo"));

        FormularioAgencia cero = formularioValido();
        cero.latitud = "0";
        cero.longitud = "0.0";
        assertEquals("Las coordenadas no pueden ser 0, 0", cero.validar().de("latitud"));
    }

    @Test
    public void map04_cambiarEstado_envíaElEstadoOpuesto() {
        RepositorioAgenciasFalso repo = new RepositorioAgenciasFalso();
        AgenciaControlador c = new AgenciaControlador(repo, Sesiones.empleado());

        c.cambiarEstado(agencia("AGE001", "1", "1", "ACTIVA"));
        c.cambiarEstado(agencia("AGE001", "1", "1", "INACTIVA"));

        assertEquals(Arrays.asList("INACTIVA", "ACTIVA"), repo.estados);
    }

    @Test
    public void s18_elClienteNoAdministraAgencias() {
        RepositorioAgenciasFalso repo = new RepositorioAgenciasFalso();
        AgenciaControlador c = new AgenciaControlador(repo, Sesiones.cliente());

        assertEquals(AgenciaControlador.SOLO_EMPLEADO, c.registrar(formularioValido()).getMensaje());
        assertEquals(AgenciaControlador.SOLO_EMPLEADO, c.listarTodas().getMensaje());
        assertEquals(0, repo.registros);
    }

    @Test
    public void rf11_formularioEstablecimiento_reglasDeLaWeb() {
        FormularioEstablecimiento f = new FormularioEstablecimiento();
        f.nombre = "Tienda Sol";
        f.ruc = "17900000000";
        f.direccion = "Calle 1";
        f.correo = "tienda@sol";
        f.cuentaReceptora = "";
        ErroresFormulario e = f.validar();

        assertEquals("El RUC debe tener 13 dígitos", e.de("ruc"));
        assertEquals("El correo electrónico no es válido", e.de("correo"));
        assertEquals("Ingrese la cuenta receptora", e.de("cuentaReceptora"));
        assertNull(e.de("nombre"));
    }

    @Test
    public void rf11_soloElEmpleadoRegistraEstablecimientos() {
        RepositorioPagoQrFalso repo = new RepositorioPagoQrFalso();
        FormularioEstablecimiento f = new FormularioEstablecimiento();
        f.nombre = "Tienda Sol";
        f.ruc = "1790000000001";
        f.direccion = "Calle 1";
        f.cuentaReceptora = "00100002";

        assertEquals(EstablecimientoControlador.SOLO_EMPLEADO,
                new EstablecimientoControlador(repo, Sesiones.cliente()).registrar(f).getMensaje());
        assertEquals(0, repo.registros);
        assertTrue(new EstablecimientoControlador(repo, Sesiones.empleado()).registrar(f).isExito());
        assertEquals(1, repo.registros);
    }
}
