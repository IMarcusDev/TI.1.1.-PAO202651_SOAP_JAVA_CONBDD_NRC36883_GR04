package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import ec.edu.monster.R;
import ec.edu.monster.modelos.data.Resultado;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Base de las listas del empleado con alta (activity_lista.xml): carga, refresco, vacío, errores y FAB. */
public abstract class ListaActivity<T> extends PantallaActivity {

    protected LinearLayout resultados;
    protected ExtendedFloatingActionButton btnAgregar;
    private SwipeRefreshLayout refrescar;
    private View prgCargando;
    private TextView lblError;
    private View lblVacio;

    protected abstract Callable<Resultado<List<T>>> consulta();

    protected abstract void mostrarElemento(T elemento);

    protected abstract void alPulsarAgregar();

    @Override
    protected int layout() {
        return R.layout.activity_lista;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resultados = findViewById(R.id.contenedorResultados);
        btnAgregar = findViewById(R.id.btnAgregar);
        refrescar = findViewById(R.id.refrescar);
        prgCargando = findViewById(R.id.prgCargando);
        lblError = findViewById(R.id.lblError);
        lblVacio = findViewById(R.id.lblVacio);

        refrescar.setColorSchemeResources(R.color.eureka_primario);
        refrescar.setOnRefreshListener(this::recargar);
        btnAgregar.setOnClickListener(v -> alPulsarAgregar());
        recargar();
    }

    protected void recargar() {
        mostrarCarga(true);
        ejecutar(consulta(), resultado -> {
            resultados.removeAllViews();
            List<T> lista = resultado.getDatos();
            lblVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
            for (T elemento : lista) {
                mostrarElemento(elemento);
            }
        });
    }

    /** Ejecuta en segundo plano; maneja sesión expirada y errores, y llama a alExito con el resultado OK. */
    protected <V> void ejecutar(Callable<Resultado<V>> tarea, Consumer<Resultado<V>> alExito) {
        mostrarCarga(true);
        lblError.setVisibility(View.GONE);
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

    protected void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisibility(View.VISIBLE);
    }

    private void mostrarCarga(boolean activo) {
        prgCargando.setVisibility(activo ? View.VISIBLE : View.GONE);
        if (!activo) {
            refrescar.setRefreshing(false);
        }
    }
}
