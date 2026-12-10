package ec.edu.monster.vista;

import android.content.Context;
import android.widget.LinearLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import ec.edu.monster.R;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.utils.Formato;

/** RF19: comprobante electrónico de un pago QR (y de su anulación, si la tuvo). */
final class ComprobantePago {

    private ComprobantePago() { }

    static void llenar(LinearLayout lista, Pago pago) {
        Context c = lista.getContext();
        Filas.agregar(lista, c.getString(R.string.dato_referencia), pago.getReferencia());
        Filas.agregar(lista, c.getString(R.string.dato_fecha), Formato.fecha(pago.getFecha()));
        Filas.agregar(lista, c.getString(R.string.pago_comercio), pago.getComercio());
        Filas.agregar(lista, c.getString(R.string.dato_ruc), pago.getRuc());
        Filas.agregar(lista, c.getString(R.string.dato_cuenta_origen), pago.getCuentaOrigen());
        Filas.agregar(lista, c.getString(R.string.dato_importe), Formato.importe(pago.getImporte(), pago.getMoneda()));
        Filas.agregar(lista, c.getString(R.string.dato_estado), pago.getEstado());
        Filas.agregar(lista, c.getString(R.string.dato_movimiento), pago.getNumeroMovimiento());
        if (pago.getNuevoSaldo() != null) {
            Filas.agregar(lista, c.getString(R.string.dato_nuevo_saldo),
                    Formato.importe(pago.getNuevoSaldo(), pago.getMoneda()));
        }
        if (pago.estaAnulado()) {
            Filas.agregar(lista, c.getString(R.string.dato_anulado_por), pago.getAnuladoPor());
            Filas.agregar(lista, c.getString(R.string.dato_motivo), pago.getMotivoAnulacion());
            Filas.agregar(lista, c.getString(R.string.dato_fecha_anulacion), Formato.fecha(pago.getFechaAnulacion()));
        }
    }

    static void mostrar(Context contexto, Pago pago) {
        LinearLayout lista = new LinearLayout(contexto);
        lista.setOrientation(LinearLayout.VERTICAL);
        int margen = contexto.getResources().getDimensionPixelSize(R.dimen.margen_dialogo);
        lista.setPadding(margen, margen / 2, margen, 0);
        llenar(lista, pago);
        new MaterialAlertDialogBuilder(contexto)
                .setTitle(R.string.comprobante_pago)
                .setView(lista)
                .setPositiveButton(R.string.cerrar, null)
                .show();
    }
}
