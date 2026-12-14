package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import androidx.annotation.Nullable;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.utils.Formato;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD10 Convertir moneda: el usuario elige el monto y la moneda; el servidor calcula el
 * equivalente con la tasa de Frankfurter (convertirMonto). Muestra la tasa, su fecha y el saldo
 * que quedaría, y ofrece «Transferir este monto». Informativo: no registra nada.
 */
public class ConversionActivity extends ConsultaCuentaActivity {

    private ConversionControlador controlador;
    private TextInputLayout tilImporte;
    private TextInputEditText txtImporte;
    private TextInputLayout tilMoneda;
    private AutoCompleteTextView txtMoneda;
    private boolean monedasCargadas;

    private ConversionControlador controlador() {
        if (controlador == null) {
            controlador = app().crearConversionControlador();
        }
        return controlador;
    }

    @Override
    protected boolean esEmpleado() {
        return controlador().esEmpleado();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.servicio_conversion);
        super.onCreate(savedInstanceState);
        tilImporte = findViewById(R.id.tilImporte);
        txtImporte = findViewById(R.id.txtImporte);
        tilMoneda = findViewById(R.id.tilMoneda);
        txtMoneda = findViewById(R.id.txtMoneda);
        tilImporte.setVisibility(View.VISIBLE);
        tilMoneda.setVisibility(View.VISIBLE);
        // revisado y aprobado por Marcos Escobar: «Monto (EUR)» con la moneda de la cuenta del cliente
        String moneda = controlador().monedaSesion();
        tilImporte.setHint(moneda == null ? getString(R.string.campo_monto_cuenta) : getString(R.string.campo_monto_moneda, moneda));
        tilImporte.setHelperText(Formato.decimales(moneda) == 0 ? getString(R.string.op_importe_ayuda_jpy) : null);
        Campos.limpiarErrorAlEscribir(tilImporte);
        txtMoneda.setOnItemClickListener((padre, vista, posicion, id) -> tilMoneda.setError(null));
        btnConsultar.setText(R.string.convertir);
        lblNota.setText(R.string.conversion_nota);
        lblNota.setVisibility(View.VISIBLE);
        cargarMonedas();
    }

    /** Paso 2: las monedas vienen del servidor (listarMonedas), sin la de la cuenta del cliente. */
    private void cargarMonedas() {
        mostrarCarga(true);
        tareas().ejecutar(controlador()::monedas, resultado -> {
            mostrarCarga(false);
            if (!activa()) {
                return;
            }
            if (!resultado.isExito() || resultado.getDatos().isEmpty()) {
                mostrarError(resultado.getMensaje());
                return;
            }
            List<Moneda> monedas = resultado.getDatos();
            txtMoneda.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, monedas));
            txtMoneda.setText(monedas.get(0).getEtiqueta(), false);
            monedasCargadas = true;
        }, error -> {
            mostrarCarga(false);
            if (activa()) {
                mostrarError(getString(R.string.error_inesperado));
            }
        });
    }

    @Override
    protected boolean validar() {
        if (!monedasCargadas) {
            cargarMonedas();
            return false;
        }
        ValidacionResultado validacion = controlador().validar(cuentaIngresada(), Campos.texto(txtImporte),
                txtMoneda.getText().toString());
        if (validacion.isValido()) {
            return true;
        }
        switch (validacion.getCampo()) {
            case CUENTA:
                Campos.mostrarError(tilCuenta, validacion.getMensaje());
                break;
            case IMPORTE:
                Campos.mostrarError(tilImporte, validacion.getMensaje());
                break;
            default:
                Campos.mostrarError(tilMoneda, validacion.getMensaje());
        }
        return false;
    }

    @Override
    protected void consultar() {
        String cuenta = cuentaIngresada();
        String importe = Campos.texto(txtImporte);
        String moneda = txtMoneda.getText().toString();
        resultados.removeAllViews();
        ejecutar(() -> controlador().convertir(cuenta, importe, moneda), resultado -> mostrar(resultado.getDatos()));
    }

    /** Paso 9: equivalente, tasa, fecha de la tasa y saldo que quedaría. */
    private void mostrar(Conversion conversion) {
        resultados.removeAllViews();
        TarjetaDatos tarjeta = TarjetaDatos.agregar(resultados, getString(R.string.dato_equivalente))
                .destacado(Formato.importe(conversion.getImporteConvertido(), conversion.getMonedaDestino()))
                .fila(getString(R.string.titulo_cuenta), conversion.getCuenta())
                .fila(getString(R.string.dato_importe), Formato.importe(conversion.getImporte(), conversion.getMonedaOrigen()))
                // revisado y aprobado por Marcos Escobar: la tasa y el saldo van con la moneda de la cuenta
                .fila(getString(R.string.dato_tasa, conversion.getMonedaOrigen(), conversion.getMonedaDestino()),
                        Formato.tasa(conversion.getTasa()))
                .fila(getString(R.string.dato_fecha_tasa), Formato.fecha(conversion.getFechaTasa()))
                .fila(getString(R.string.dato_saldo_restante),
                        Formato.importe(conversion.getSaldoRestante(), conversion.getMonedaOrigen()))
                .fila(getString(R.string.dato_proveedor), conversion.getProveedor());
        // revisado y aprobado por Marcos Escobar: «Transferir este monto» solo lleva el importe (y la cuenta)
        tarjeta.accion(getString(R.string.transferir_este_monto), v -> startActivity(PrincipalActivity.transferir(this,
                conversion.getCuenta(), conversion.getImporte().toPlainString())));
    }
}
