package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.modelos.data.Resultado;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Base de las pantallas que consultan una cuenta (activity_consulta_cuenta.xml): el empleado la
 * escribe; el cliente usa la de su sesión y el campo se oculta (S8). Muestra carga y errores.
 */
public abstract class ConsultaCuentaActivity extends PantallaActivity {

    protected TextInputLayout tilCuenta;
    protected TextInputEditText txtCuenta;
    protected MaterialButton btnConsultar;
    protected LinearLayout resultados;
    protected TextView lblNota;
    private View prgCargando;
    private TextView lblError;
    private boolean cargando;

    /** true si el perfil de la sesión es Empleado. */
    protected abstract boolean esEmpleado();

    /** Valida el formulario; devuelve false si hay errores (ya mostrados). */
    protected abstract boolean validar();

    /** Inicia la consulta (llama a {@link #ejecutar}). */
    protected abstract void consultar();

    @Override
    protected int layout() {
        return R.layout.activity_consulta_cuenta;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tilCuenta = findViewById(R.id.tilCuenta);
        txtCuenta = findViewById(R.id.txtCuenta);
        btnConsultar = findViewById(R.id.btnConsultar);
        resultados = findViewById(R.id.contenedorResultados);
        lblNota = findViewById(R.id.lblNota);
        prgCargando = findViewById(R.id.prgCargando);
        lblError = findViewById(R.id.lblError);

        tilCuenta.setVisibility(esEmpleado() ? View.VISIBLE : View.GONE);
        Campos.limpiarErrorAlEscribir(tilCuenta);
        txtCuenta.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_DONE) {
                alPulsarConsultar();
                return true;
            }
            return false;
        });
        btnConsultar.setOnClickListener(v -> alPulsarConsultar());
    }

    protected String cuentaIngresada() {
        return Campos.texto(txtCuenta);
    }

    private void alPulsarConsultar() {
        if (cargando) {
            return;
        }
        Campos.ocultarTeclado(btnConsultar);
        ocultarError();
        if (validar()) {
            consultar();
        }
    }

    /** Ejecuta la tarea fuera del hilo principal y entrega el resultado si no expiró la sesión. */
    protected <T> void ejecutar(Callable<Resultado<T>> tarea, Consumer<Resultado<T>> alExito) {
        mostrarCarga(true);
        tareas().ejecutar(tarea, resultado -> {
            mostrarCarga(false);
            if (!activa()) {
                return;
            }
            if (resultado.isSesionExpirada()) {
                volverAlLogin(resultado.getMensaje());
                return;
            }
            if (!resultado.isExito()) {
                mostrarError(resultado.getMensaje());
                return;
            }
            alExito.accept(resultado);
        }, error -> {
            mostrarCarga(false);
            if (activa()) {
                mostrarError(getString(R.string.error_inesperado));
            }
        });
    }

    protected void mostrarCarga(boolean activo) {
        cargando = activo;
        prgCargando.setVisibility(activo ? View.VISIBLE : View.GONE);
        btnConsultar.setEnabled(!activo);
    }

    protected void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisibility(View.VISIBLE);
    }

    protected void ocultarError() {
        lblError.setVisibility(View.GONE);
    }
}
