package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.ErroresFormulario;
import ec.edu.monster.controlador.FormularioAgencia;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import java.util.List;
import java.util.concurrent.Callable;

/** S18: el Empleado registra agencias y las activa o desactiva. Una agencia INACTIVA no aparece en el mapa (MAP04). */
public class AdminAgenciasActivity extends ListaActivity<Agencia> {

    private AgenciaControlador controlador;

    private AgenciaControlador controlador() {
        if (controlador == null) {
            controlador = app().crearAgenciaControlador();
        }
        return controlador;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.servicio_admin_agencias);
        super.onCreate(savedInstanceState);
        btnAgregar.setText(R.string.registrar_agencia);
    }

    @Override
    protected Callable<Resultado<List<Agencia>>> consulta() {
        return controlador()::listarTodas;
    }

    @Override
    protected void mostrarElemento(Agencia agencia) {
        boolean activa = Agencia.ESTADO_ACTIVA.equals(agencia.getEstado());
        TarjetaDatos tarjeta = TarjetaDatos.agregar(resultados, agencia.getCodigo() + " · " + agencia.getNombre())
                .fila(getString(R.string.dato_estado), agencia.getEstado())
                .fila(getString(R.string.dato_direccion), agencia.getDireccion())
                .fila(getString(R.string.campo_ciudad), agencia.getCiudad() + ", " + agencia.getProvincia())
                .fila(getString(R.string.campo_latitud), texto(agencia.getLatitud()))
                .fila(getString(R.string.campo_longitud), texto(agencia.getLongitud()));
        String accion = getString(activa ? R.string.desactivar : R.string.activar);
        tarjeta.accion(accion, v -> confirmarCambio(agencia, accion));
    }

    private static String texto(java.math.BigDecimal valor) {
        return valor != null ? valor.toPlainString() : null;
    }

    private void confirmarCambio(Agencia agencia, String accion) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(getString(R.string.cambiar_estado_pregunta, accion, agencia.getNombre()))
                .setPositiveButton(accion, (d, b) -> ejecutar(() -> controlador().cambiarEstado(agencia),
                        resultado -> {
                            avisar(resultado.getMensaje());
                            recargar();
                        }))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    @Override
    protected void alPulsarAgregar() {
        View formulario = getLayoutInflater().inflate(R.layout.dialogo_agencia, null, false);
        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.registrar_agencia)
                .setView(formulario)
                .setPositiveButton(R.string.registrar, null)
                .setNegativeButton(R.string.cancelar, null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> registrar(dialogo, formulario)));
        dialogo.show();
    }

    private void registrar(AlertDialog dialogo, View vista) {
        FormularioAgencia formulario = new FormularioAgencia();
        formulario.codigo = texto(vista, R.id.txtCodigo);
        formulario.nombre = texto(vista, R.id.txtNombre);
        formulario.direccion = texto(vista, R.id.txtDireccion);
        formulario.ciudad = texto(vista, R.id.txtCiudad);
        formulario.provincia = texto(vista, R.id.txtProvincia);
        formulario.telefono = texto(vista, R.id.txtTelefono);
        formulario.correo = texto(vista, R.id.txtCorreo);
        formulario.latitud = texto(vista, R.id.txtLatitud);
        formulario.longitud = texto(vista, R.id.txtLongitud);
        formulario.horario = texto(vista, R.id.txtHorario);
        formulario.servicios = texto(vista, R.id.txtServicios);

        ErroresFormulario errores = formulario.validar();
        mostrarErrores(vista, errores);
        if (errores.hayErrores()) {
            return;
        }
        dialogo.dismiss();
        ejecutar(() -> controlador().registrar(formulario), resultado -> {
            avisar(resultado.getMensaje());
            recargar();
        });
    }

    private static void mostrarErrores(View vista, ErroresFormulario errores) {
        error(vista, R.id.tilCodigo, errores.de("codigo"));
        error(vista, R.id.tilNombre, errores.de("nombre"));
        error(vista, R.id.tilDireccion, errores.de("direccion"));
        error(vista, R.id.tilCiudad, errores.de("ciudad"));
        error(vista, R.id.tilProvincia, errores.de("provincia"));
        error(vista, R.id.tilTelefono, errores.de("telefono"));
        error(vista, R.id.tilCorreo, errores.de("correo"));
        error(vista, R.id.tilLatitud, errores.de("latitud"));
        error(vista, R.id.tilLongitud, errores.de("longitud"));
        error(vista, R.id.tilHorario, errores.de("horario"));
        error(vista, R.id.tilServicios, errores.de("servicios"));
    }

    static String texto(View vista, int id) {
        return Campos.texto((EditText) vista.findViewById(id));
    }

    static void error(View vista, int id, String mensaje) {
        ((TextInputLayout) vista.findViewById(id)).setError(mensaje);
    }

    private void avisar(String mensaje) {
        if (mensaje != null && !mensaje.isEmpty()) {
            Snackbar.make(resultados, mensaje, Snackbar.LENGTH_LONG).show();
        }
    }
}
