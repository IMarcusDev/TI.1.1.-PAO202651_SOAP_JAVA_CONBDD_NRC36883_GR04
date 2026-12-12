package ec.edu.monster.vista;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.WriterException;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ErroresFormulario;
import ec.edu.monster.controlador.EstablecimientoControlador;
import ec.edu.monster.controlador.FormularioEstablecimiento;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Resultado;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;

/** RF11-RF12 (Empleado): comercios registrados, alta y la imagen de su QR para imprimir o compartir. */
public class EstablecimientosActivity extends ListaActivity<Establecimiento> {

    private EstablecimientoControlador controlador;

    private EstablecimientoControlador controlador() {
        if (controlador == null) {
            controlador = app().crearEstablecimientoControlador();
        }
        return controlador;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.servicio_establecimientos);
        super.onCreate(savedInstanceState);
        btnAgregar.setText(R.string.registrar_establecimiento);
    }

    @Override
    protected Callable<Resultado<List<Establecimiento>>> consulta() {
        return controlador()::listar;
    }

    @Override
    protected void mostrarElemento(Establecimiento e) {
        TarjetaDatos tarjeta = TarjetaDatos.agregar(resultados, e.getNombre())
                .fila(getString(R.string.dato_estado), e.getEstado())
                .fila(getString(R.string.dato_ruc), e.getRuc())
                .fila(getString(R.string.dato_direccion), e.getDireccion())
                .fila(getString(R.string.campo_cuenta_receptora), e.getCuentaReceptora());
        if (!e.getContenidoQr().isEmpty()) {
            tarjeta.accion(getString(R.string.ver_qr), v -> mostrarQr(e));
        }
    }

    private void mostrarQr(Establecimiento e) {
        Bitmap imagen;
        try {
            imagen = ImagenQr.generar(e.getContenidoQr());
        } catch (WriterException | IllegalArgumentException ex) {
            mostrarError(getString(R.string.error_inesperado));
            return;
        }
        View vista = getLayoutInflater().inflate(R.layout.dialogo_qr, null, false);
        ((ImageView) vista.findViewById(R.id.imgQr)).setImageBitmap(imagen);
        ((TextView) vista.findViewById(R.id.lblContenidoQr)).setText(e.getContenidoQr());
        new MaterialAlertDialogBuilder(this)
                .setTitle(e.getNombre())
                .setView(vista)
                .setPositiveButton(R.string.compartir_qr, (d, b) -> compartir(imagen, e.getNombre()))
                .setNegativeButton(R.string.cerrar, null)
                .show();
    }

    private void compartir(Bitmap imagen, String nombre) {
        try {
            ImagenQr.compartir(this, imagen, nombre);
        } catch (IOException | RuntimeException ex) {
            mostrarError(getString(R.string.error_inesperado));
        }
    }

    @Override
    protected void alPulsarAgregar() {
        View formulario = getLayoutInflater().inflate(R.layout.dialogo_establecimiento, null, false);
        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.registrar_establecimiento)
                .setView(formulario)
                .setPositiveButton(R.string.registrar, null)
                .setNegativeButton(R.string.cancelar, null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> registrar(dialogo, formulario)));
        dialogo.show();
    }

    private void registrar(AlertDialog dialogo, View vista) {
        FormularioEstablecimiento f = new FormularioEstablecimiento();
        f.nombre = AdminAgenciasActivity.texto(vista, R.id.txtNombre);
        f.ruc = AdminAgenciasActivity.texto(vista, R.id.txtRuc);
        f.direccion = AdminAgenciasActivity.texto(vista, R.id.txtDireccion);
        f.telefono = AdminAgenciasActivity.texto(vista, R.id.txtTelefono);
        f.correo = AdminAgenciasActivity.texto(vista, R.id.txtCorreo);
        f.cuentaReceptora = AdminAgenciasActivity.texto(vista, R.id.txtCuentaReceptora);

        ErroresFormulario errores = f.validar();
        AdminAgenciasActivity.error(vista, R.id.tilNombre, errores.de("nombre"));
        AdminAgenciasActivity.error(vista, R.id.tilRuc, errores.de("ruc"));
        AdminAgenciasActivity.error(vista, R.id.tilDireccion, errores.de("direccion"));
        AdminAgenciasActivity.error(vista, R.id.tilTelefono, errores.de("telefono"));
        AdminAgenciasActivity.error(vista, R.id.tilCorreo, errores.de("correo"));
        AdminAgenciasActivity.error(vista, R.id.tilCuentaReceptora, errores.de("cuentaReceptora"));
        if (errores.hayErrores()) {
            return;
        }
        dialogo.dismiss();
        ejecutar(() -> controlador().registrar(f), resultado -> {
            String mensaje = resultado.getMensaje();
            if (mensaje != null && !mensaje.isEmpty()) {
                Snackbar.make(resultados, mensaje, Snackbar.LENGTH_LONG).show();
            }
            recargar();
            mostrarQr(resultado.getDatos());
        });
    }
}
