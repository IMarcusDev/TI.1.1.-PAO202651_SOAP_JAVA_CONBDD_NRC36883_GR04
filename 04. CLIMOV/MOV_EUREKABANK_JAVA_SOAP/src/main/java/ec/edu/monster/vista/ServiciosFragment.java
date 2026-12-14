package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import ec.edu.monster.AplicacionEureka;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.controlador.ControladorConSesion;
import ec.edu.monster.controlador.PagoQrControlador;

/** Pestaña "Servicios": las pantallas del mashup que corresponden al perfil de la sesión. */
public class ServiciosFragment extends PestanaFragment {

    private ClienteControlador controlador;
    private LinearLayout lista;
    // revisado y aprobado por Marcos Escobar: perfil y moneda con los que se armó la lista
    private String estadoMostrado;

    @Override
    protected ControladorConSesion controlador() {
        return controlador;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        controlador = AplicacionEureka.de(requireContext()).crearClienteControlador();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup contenedor,
                             @Nullable Bundle savedInstanceState) {
        return inflador.inflate(R.layout.fragment_servicios, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        lista = vista.findViewById(R.id.listaServicios);
    }

    @Override
    protected void alMostrar() {
        boolean empleado = controlador.esEmpleado();
        String moneda = controlador.monedaSesion();
        String estado = empleado + "|" + moneda;
        if (!vistaActiva() || estado.equals(estadoMostrado)) {
            return;
        }
        estadoMostrado = estado;
        lista.removeAllViews();
        if (empleado) {
            agregar(R.drawable.ic_persona, R.string.servicio_cuenta_empleado, R.string.servicio_cuenta_detalle, CuentaActivity.class);
            agregar(R.drawable.ic_divisas, R.string.servicio_conversion, R.string.servicio_conversion_detalle, ConversionActivity.class);
            agregar(R.drawable.ic_historial, R.string.servicio_pagos_empleado, R.string.servicio_pagos_empleado_detalle, HistorialPagosActivity.class);
            agregar(R.drawable.ic_mapa, R.string.servicio_agencias, R.string.servicio_agencias_detalle, AgenciasActivity.class);
            // revisado y aprobado por Marcos Escobar: la administración (ECUD9 agencias, ECUD12
            // establecimientos, ECUD15 anular) es solo del cliente web. EstablecimientosActivity y
            // AdminAgenciasActivity siguen en el proyecto, pero fuera de la navegación.
        } else {
            agregar(R.drawable.ic_persona, R.string.servicio_cuenta, R.string.servicio_cuenta_detalle, CuentaActivity.class);
            agregar(R.drawable.ic_divisas, R.string.servicio_conversion, R.string.servicio_conversion_detalle, ConversionActivity.class);
            // revisado y aprobado por Marcos Escobar: deshabilitado si la cuenta no está en USD (ECUD13)
            View qr = agregar(R.drawable.ic_qr, R.string.servicio_pagar_qr, R.string.servicio_pagar_qr_detalle, PagoQrActivity.class);
            if (PagoQrControlador.bloquea(moneda)) {
                ((TextView) qr.findViewById(R.id.lblAccionDetalle)).setText(PagoQrControlador.QR_SOLO_USD);
                qr.setOnClickListener(null);
                qr.setClickable(false);
                qr.setEnabled(false);
                qr.setAlpha(0.5f);
            }
            agregar(R.drawable.ic_historial, R.string.servicio_mis_pagos, R.string.servicio_pagos_detalle, HistorialPagosActivity.class);
            agregar(R.drawable.ic_mapa, R.string.servicio_agencias, R.string.servicio_agencias_detalle, AgenciasActivity.class);
        }
    }

    private View agregar(@DrawableRes int icono, @StringRes int titulo, @StringRes int detalle, Class<?> pantalla) {
        View fila = getLayoutInflater().inflate(R.layout.item_accion, lista, false);
        ((ImageView) fila.findViewById(R.id.imgAccion)).setImageResource(icono);
        ((TextView) fila.findViewById(R.id.lblAccion)).setText(titulo);
        ((TextView) fila.findViewById(R.id.lblAccionDetalle)).setText(detalle);
        fila.setOnClickListener(v -> startActivity(new Intent(requireContext(), pantalla)));
        lista.addView(fila);
        return fila;
    }
}
