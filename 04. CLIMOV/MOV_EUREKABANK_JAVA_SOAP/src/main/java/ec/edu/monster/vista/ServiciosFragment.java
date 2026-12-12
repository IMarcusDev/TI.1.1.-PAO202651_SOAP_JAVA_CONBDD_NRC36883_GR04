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

/** Pestaña "Servicios": las pantallas del mashup que corresponden al perfil de la sesión. */
public class ServiciosFragment extends PestanaFragment {

    private ClienteControlador controlador;
    private LinearLayout lista;
    private Boolean perfilEmpleadoMostrado;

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
        if (!vistaActiva() || Boolean.valueOf(empleado).equals(perfilEmpleadoMostrado)) {
            return;
        }
        perfilEmpleadoMostrado = empleado;
        lista.removeAllViews();
        if (empleado) {
            agregar(R.drawable.ic_persona, R.string.servicio_cuenta_empleado, R.string.servicio_cuenta_detalle, CuentaActivity.class);
            agregar(R.drawable.ic_divisas, R.string.servicio_conversion, R.string.servicio_conversion_detalle, ConversionActivity.class);
            agregar(R.drawable.ic_tienda, R.string.servicio_establecimientos, R.string.servicio_establecimientos_detalle, EstablecimientosActivity.class);
            agregar(R.drawable.ic_historial, R.string.servicio_pagos_empleado, R.string.servicio_pagos_empleado_detalle, HistorialPagosActivity.class);
            agregar(R.drawable.ic_mapa, R.string.servicio_agencias, R.string.servicio_agencias_detalle, AgenciasActivity.class);
            agregar(R.drawable.ic_banco, R.string.servicio_admin_agencias, R.string.servicio_admin_agencias_detalle, AdminAgenciasActivity.class);
        } else {
            agregar(R.drawable.ic_persona, R.string.servicio_cuenta, R.string.servicio_cuenta_detalle, CuentaActivity.class);
            agregar(R.drawable.ic_divisas, R.string.servicio_conversion, R.string.servicio_conversion_detalle, ConversionActivity.class);
            agregar(R.drawable.ic_qr, R.string.servicio_pagar_qr, R.string.servicio_pagar_qr_detalle, PagoQrActivity.class);
            agregar(R.drawable.ic_historial, R.string.servicio_mis_pagos, R.string.servicio_pagos_detalle, HistorialPagosActivity.class);
            agregar(R.drawable.ic_mapa, R.string.servicio_agencias, R.string.servicio_agencias_detalle, AgenciasActivity.class);
        }
    }

    private void agregar(@DrawableRes int icono, @StringRes int titulo, @StringRes int detalle, Class<?> pantalla) {
        View fila = getLayoutInflater().inflate(R.layout.item_accion, lista, false);
        ((ImageView) fila.findViewById(R.id.imgAccion)).setImageResource(icono);
        ((TextView) fila.findViewById(R.id.lblAccion)).setText(titulo);
        ((TextView) fila.findViewById(R.id.lblAccionDetalle)).setText(detalle);
        fila.setOnClickListener(v -> startActivity(new Intent(requireContext(), pantalla)));
        lista.addView(fila);
    }
}
