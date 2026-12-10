package ec.edu.monster.vista;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import ec.edu.monster.R;

/** Tarjeta (tarjeta_datos.xml) con título, valor destacado opcional, filas etiqueta-valor y acciones. */
final class TarjetaDatos {

    final View vista;
    private final LinearLayout lista;
    private final LinearLayout acciones;
    private final TextView destacado;

    private TarjetaDatos(View vista) {
        this.vista = vista;
        this.lista = vista.findViewById(R.id.listaDatos);
        this.acciones = vista.findViewById(R.id.barraAcciones);
        this.destacado = vista.findViewById(R.id.lblDestacado);
    }

    static TarjetaDatos agregar(LinearLayout contenedor, String titulo) {
        View vista = LayoutInflater.from(contenedor.getContext()).inflate(R.layout.tarjeta_datos, contenedor, false);
        ((TextView) vista.findViewById(R.id.lblTituloTarjeta)).setText(titulo);
        contenedor.addView(vista);
        return new TarjetaDatos(vista);
    }

    TarjetaDatos destacado(String texto) {
        destacado.setText(texto);
        destacado.setVisibility(View.VISIBLE);
        return this;
    }

    TarjetaDatos fila(String etiqueta, String valor) {
        Filas.agregar(lista, etiqueta, valor);
        return this;
    }

    MaterialButton accion(String texto, View.OnClickListener alPulsar) {
        MaterialButton boton = (MaterialButton) LayoutInflater.from(vista.getContext())
                .inflate(R.layout.boton_accion, acciones, false);
        boton.setText(texto);
        boton.setOnClickListener(alPulsar);
        acciones.addView(boton);
        acciones.setVisibility(View.VISIBLE);
        return boton;
    }

    TarjetaDatos alPulsar(View.OnClickListener alPulsar) {
        vista.setClickable(true);
        vista.setFocusable(true);
        vista.setOnClickListener(alPulsar);
        return this;
    }
}
