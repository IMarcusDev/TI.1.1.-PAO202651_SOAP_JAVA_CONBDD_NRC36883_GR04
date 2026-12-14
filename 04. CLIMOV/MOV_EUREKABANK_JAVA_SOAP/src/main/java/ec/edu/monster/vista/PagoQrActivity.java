package ec.edu.monster.vista;

import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.zxing.client.android.Intents;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import ec.edu.monster.AplicacionEureka;
import ec.edu.monster.R;
import ec.edu.monster.controlador.PagoQrControlador;
import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * RF13-RF19 (Cliente). El estado de la solicitud (comercio, clave de idempotencia, pago) vive en un
 * ViewModel: girar la pantalla no abre otra solicitud ni genera otra clave. Tras pagar, la pantalla
 * queda en "Este pago ya fue realizado" y pagar otra vez exige un nuevo escaneo (S5).
 */
public class PagoQrActivity extends PantallaActivity {

    /** Sobrevive a los cambios de configuración mientras la pantalla está abierta. */
    public static class Estado extends AndroidViewModel {
        final PagoQrControlador controlador;

        public Estado(@NonNull Application aplicacion) {
            super(aplicacion);
            controlador = ((AplicacionEureka) aplicacion).crearPagoQrControlador();
        }
    }

    private PagoQrControlador controlador;
    private View prgCargando;
    private TextView lblError;
    private View tarjetaPago;
    private View tarjetaRealizado;
    private TextView lblComercio;
    private LinearLayout listaComercio;
    private LinearLayout listaComprobante;
    private TextInputLayout tilCodigoQr;
    private TextInputEditText txtCodigoQr;
    private TextInputLayout tilImporte;
    private TextInputEditText txtImporte;
    private MaterialButton btnPagar;
    private MaterialButton btnEscanear;
    private MaterialButton btnValidar;
    private boolean ocupado;

    private final ActivityResultLauncher<ScanOptions> escanear = registerForActivityResult(new ScanContract(),
            resultado -> {
                if (resultado.getContents() != null) {
                    abrir(resultado.getContents());
                } else if (sinPermisoCamara(resultado.getOriginalIntent())) {
                    // revisado y aprobado por Marcos Escobar: mensaje del ECUD13 y se ofrece el ingreso manual
                    lblError.setText(R.string.camara_no_disponible);
                    lblError.setVisibility(View.VISIBLE);
                    txtCodigoQr.requestFocus();
                }
            });

    @Override
    protected int layout() {
        return R.layout.activity_pago_qr;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.servicio_pagar_qr);
        super.onCreate(savedInstanceState);
        controlador = new ViewModelProvider(this).get(Estado.class).controlador;

        prgCargando = findViewById(R.id.prgCargando);
        lblError = findViewById(R.id.lblError);
        tarjetaPago = findViewById(R.id.tarjetaPago);
        tarjetaRealizado = findViewById(R.id.tarjetaRealizado);
        lblComercio = findViewById(R.id.lblComercio);
        listaComercio = findViewById(R.id.listaComercio);
        listaComprobante = findViewById(R.id.listaComprobante);
        tilCodigoQr = findViewById(R.id.tilCodigoQr);
        txtCodigoQr = findViewById(R.id.txtCodigoQr);
        tilImporte = findViewById(R.id.tilImporte);
        txtImporte = findViewById(R.id.txtImporte);
        btnPagar = findViewById(R.id.btnPagar);
        btnEscanear = findViewById(R.id.btnEscanear);
        btnValidar = findViewById(R.id.btnValidar);

        Campos.limpiarErrorAlEscribir(tilCodigoQr, tilImporte);
        btnEscanear.setOnClickListener(v -> escanear.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(getString(R.string.escanear_indicacion))
                .setBeepEnabled(false)
                .setOrientationLocked(false)
                .addExtra(Intents.Scan.SHOW_MISSING_CAMERA_PERMISSION_DIALOG, false)));
        btnValidar.setOnClickListener(v -> abrir(Campos.texto(txtCodigoQr)));
        btnPagar.setOnClickListener(v -> confirmar());
        findViewById(R.id.btnNuevoPago).setOnClickListener(v -> {
            controlador.nuevoPago();
            txtCodigoQr.setText("");
            txtImporte.setText("");
            mostrarEstado();
        });
        mostrarEstado();
        // revisado y aprobado por Marcos Escobar: cuentas que no están en USD no pagan con QR (ECUD13)
        if (controlador.bloqueadoPorMoneda()) {
            lblError.setText(PagoQrControlador.QR_SOLO_USD);
            lblError.setVisibility(View.VISIBLE);
            btnEscanear.setEnabled(false);
            btnValidar.setEnabled(false);
            tilCodigoQr.setEnabled(false);
        }
    }

    private void mostrarEstado() {
        PagoQrControlador.Solicitud solicitud = controlador.getSolicitud();
        boolean abierta = solicitud != null && !solicitud.estaCerrada();
        boolean cerrada = solicitud != null && solicitud.estaCerrada();
        tarjetaPago.setVisibility(abierta ? View.VISIBLE : View.GONE);
        tarjetaRealizado.setVisibility(cerrada ? View.VISIBLE : View.GONE);
        if (abierta) {
            Comercio comercio = solicitud.getComercio();
            lblComercio.setText(comercio.getNombre());
            listaComercio.removeAllViews();
            Filas.agregar(listaComercio, getString(R.string.dato_ruc), comercio.getRuc());
            Filas.agregar(listaComercio, getString(R.string.dato_direccion), comercio.getDireccion());
            Filas.agregar(listaComercio, getString(R.string.dato_cuenta_origen), controlador.cuentaOrigen());
        }
        if (cerrada) {
            // revisado y aprobado por Marcos Escobar: "Este pago ya fue realizado" queda solo para el reintento
            ((TextView) findViewById(R.id.lblPagoTitulo)).setText(solicitud.getMensajePago());
            listaComprobante.removeAllViews();
            ComprobantePago.llenar(listaComprobante, solicitud.getPago());
        }
    }

    private void abrir(String contenido) {
        Campos.ocultarTeclado(btnValidar);
        ejecutar(() -> controlador.abrir(contenido), resultado -> {
            txtImporte.setText("");
            mostrarEstado();
            txtImporte.requestFocus();
        });
    }

    private void confirmar() {
        PagoQrControlador.Solicitud solicitud = controlador.getSolicitud();
        if (solicitud == null || ocupado) {
            return;
        }
        String importe = Campos.texto(txtImporte);
        String error = controlador.errorImporte(importe);
        if (error != null) {
            Campos.mostrarError(tilImporte, error);
            return;
        }
        Campos.ocultarTeclado(btnPagar);
        String monto = Formato.importe(ec.edu.monster.controlador.ValidadorDatos.convertirImporte(importe), "USD");
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirmar_pago)
                .setMessage(getString(R.string.confirmar_pago_pregunta, monto, solicitud.getComercio().getNombre(),
                        controlador.cuentaOrigen()))
                .setPositiveButton(R.string.pagar, (d, b) -> ejecutar(() -> controlador.pagar(importe),
                        resultado -> mostrarEstado()))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private <T> void ejecutar(Callable<Resultado<T>> tarea, Consumer<Resultado<T>> alExito) {
        if (ocupado) {
            return;
        }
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
                lblError.setText(resultado.getMensaje());
                lblError.setVisibility(View.VISIBLE);
                mostrarEstado();
                return;
            }
            alExito.accept(resultado);
        }, error -> {
            mostrarCarga(false);
            if (activa()) {
                lblError.setText(R.string.error_inesperado);
                lblError.setVisibility(View.VISIBLE);
            }
        });
    }

    // revisado y aprobado por Marcos Escobar: el lector marca el permiso negado en el intent de respuesta
    private static boolean sinPermisoCamara(@Nullable Intent respuesta) {
        return respuesta != null && respuesta.getBooleanExtra(Intents.Scan.MISSING_CAMERA_PERMISSION, false);
    }

    private void mostrarCarga(boolean activo) {
        ocupado = activo;
        prgCargando.setVisibility(activo ? View.VISIBLE : View.GONE);
        btnPagar.setEnabled(!activo);
        btnEscanear.setEnabled(!activo);
        btnValidar.setEnabled(!activo);
    }
}
