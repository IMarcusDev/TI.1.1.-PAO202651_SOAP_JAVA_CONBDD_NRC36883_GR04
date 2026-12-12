package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.PagosControlador;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.utils.Formato;
import java.util.List;

/** RF19-RF21: pagos QR de una cuenta, su comprobante y (solo el Empleado) la anulación con motivo. */
public class HistorialPagosActivity extends ConsultaCuentaActivity {

    private PagosControlador controlador;

    private PagosControlador controlador() {
        if (controlador == null) {
            controlador = app().crearPagosControlador();
        }
        return controlador;
    }

    @Override
    protected boolean esEmpleado() {
        return controlador().esEmpleado();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(controlador().esEmpleado() ? R.string.servicio_pagos_empleado : R.string.servicio_mis_pagos);
        super.onCreate(savedInstanceState);
        if (!esEmpleado() && controlador().haySesion()) {
            consultar();
        }
    }

    @Override
    protected boolean validar() {
        String error = controlador().errorCuenta(cuentaIngresada());
        if (error != null) {
            Campos.mostrarError(tilCuenta, error);
            return false;
        }
        return true;
    }

    @Override
    protected void consultar() {
        String cuenta = cuentaIngresada();
        ejecutar(() -> controlador().historial(cuenta), resultado -> mostrar(resultado.getDatos()));
    }

    private void mostrar(List<Pago> pagos) {
        resultados.removeAllViews();
        lblNota.setVisibility(pagos.isEmpty() ? View.VISIBLE : View.GONE);
        lblNota.setText(R.string.lista_vacia);
        for (Pago pago : pagos) {
            TarjetaDatos tarjeta = TarjetaDatos.agregar(resultados, pago.getComercio())
                    .destacado(Formato.importe(pago.getImporte(), pago.getMoneda()))
                    .fila(getString(R.string.dato_fecha), Formato.fecha(pago.getFecha()))
                    .fila(getString(R.string.dato_referencia), pago.getReferencia())
                    .fila(getString(R.string.dato_estado), pago.getEstado());
            tarjeta.accion(getString(R.string.ver_comprobante), v -> ComprobantePago.mostrar(this, pago));
            if (controlador().puedeAnular(pago)) {
                tarjeta.accion(getString(R.string.anular), v -> pedirMotivo(pago));
            }
        }
    }

    private void pedirMotivo(Pago pago) {
        View vista = getLayoutInflater().inflate(R.layout.dialogo_motivo, null, false);
        TextInputLayout tilMotivo = vista.findViewById(R.id.tilMotivo);
        EditText txtMotivo = vista.findViewById(R.id.txtMotivo);
        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.anular_pago)
                .setMessage(pago.getReferencia() + " · " + Formato.importe(pago.getImporte(), pago.getMoneda()))
                .setView(vista)
                .setPositiveButton(R.string.anular, null)
                .setNegativeButton(R.string.cancelar, null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String motivo = Campos.texto(txtMotivo);
            String error = controlador().errorMotivo(motivo);
            tilMotivo.setError(error);
            if (error != null) {
                return;
            }
            dialogo.dismiss();
            ejecutar(() -> controlador().anular(pago, motivo), resultado -> {
                ComprobantePago.mostrar(this, resultado.getDatos());
                consultar();
            });
        }));
        dialogo.show();
    }
}
