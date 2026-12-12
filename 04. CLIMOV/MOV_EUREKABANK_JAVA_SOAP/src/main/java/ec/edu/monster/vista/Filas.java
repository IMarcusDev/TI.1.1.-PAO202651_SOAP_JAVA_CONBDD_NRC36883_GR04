package ec.edu.monster.vista;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ec.edu.monster.R;
import ec.edu.monster.utils.Formato;

/** Filas etiqueta-valor (item_dato) para las tarjetas de datos de las pantallas del mashup. */
final class Filas {

    private Filas() { }

    static void limpiar(LinearLayout contenedor) {
        contenedor.removeAllViews();
    }

    static void agregar(LinearLayout contenedor, String etiqueta, String valor) {
        View fila = LayoutInflater.from(contenedor.getContext()).inflate(R.layout.item_dato, contenedor, false);
        ((TextView) fila.findViewById(R.id.lblEtiqueta)).setText(etiqueta);
        ((TextView) fila.findViewById(R.id.lblValor)).setText(
                valor == null || valor.trim().isEmpty() ? Formato.SIN_DATO : valor);
        contenedor.addView(fila);
    }
}
