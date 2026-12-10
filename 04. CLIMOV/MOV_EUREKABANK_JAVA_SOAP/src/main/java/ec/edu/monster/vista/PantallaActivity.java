package ec.edu.monster.vista;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import ec.edu.monster.AplicacionEureka;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ControladorConSesion;
import ec.edu.monster.servicios.EjecutorTareas;

/**
 * Pantalla secundaria del mashup: barra con botón Atrás y, salvo las públicas (agencias),
 * verificación de la sesión cada vez que se muestra, igual que las pestañas.
 */
public abstract class PantallaActivity extends AppCompatActivity {

    protected MaterialToolbar barra;

    @LayoutRes
    protected abstract int layout();

    /** Las pantallas públicas (mapa de agencias) devuelven false. */
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.WHITE, Color.WHITE));
        setContentView(layout());

        barra = findViewById(R.id.barraSuperior);
        barra.setTitle(getTitle());
        barra.setNavigationIcon(R.drawable.ic_atras);
        barra.setNavigationContentDescription(R.string.atras);
        barra.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        AjusteBordes.barraSuperior(barra);

        View contenido = findViewById(R.id.contenido);
        if (contenido != null) {
            AjusteBordes.contenidoInferior(contenido);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requiereSesion() && !app().crearLoginControlador().haySesion()) {
            volverAlLogin(ControladorConSesion.MENSAJE_SESION_EXPIRADA);
        }
    }

    protected AplicacionEureka app() {
        return AplicacionEureka.de(this);
    }

    protected EjecutorTareas tareas() {
        return app().getTareas();
    }

    protected void volverAlLogin(String aviso) {
        NavegacionSesion.volverAlLogin(this, aviso);
    }

    protected boolean activa() {
        return !isFinishing() && !isDestroyed();
    }
}
