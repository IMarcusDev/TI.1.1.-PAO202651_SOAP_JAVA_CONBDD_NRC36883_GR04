package ec.edu.monster.vista;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import androidx.annotation.Nullable;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.utils.Formato;

/** RF08-RF09: saldo de la cuenta (SOAP) convertido a otra moneda con la tasa de una API REST externa. */
public class ConversionActivity extends ConsultaCuentaActivity {

    private ConversionControlador controlador;
    private TextInputLayout tilMoneda;
    private AutoCompleteTextView txtMoneda;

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
        tilMoneda = findViewById(R.id.tilMoneda);
        txtMoneda = findViewById(R.id.txtMoneda);
        tilMoneda.setVisibility(View.VISIBLE);
        txtMoneda.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, controlador().etiquetasMonedas()));
        txtMoneda.setText(controlador().etiquetasMonedas().get(0), false);
        txtMoneda.setOnItemClickListener((padre, vista, posicion, id) -> tilMoneda.setError(null));
        btnConsultar.setText(R.string.convertir);
        lblNota.setText(R.string.conversion_nota);
        lblNota.setVisibility(View.VISIBLE);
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
        String moneda = txtMoneda.getText().toString();
        ejecutar(() -> controlador().convertir(cuenta, moneda), resultado -> mostrar(resultado.getDatos()));
    }

    private void mostrar(Conversion conversion) {
        resultados.removeAllViews();
        TarjetaDatos tarjeta = TarjetaDatos.agregar(resultados, getString(R.string.dato_equivalente))
                .destacado(Formato.importe(conversion.getResultado(), conversion.getMonedaDestino()))
                .fila(getString(R.string.titulo_cuenta), conversion.getCuenta().getNumero())
                .fila(getString(R.string.titulo_titular), conversion.getCuenta().getTitular())
                .fila(getString(R.string.dato_saldo_usd), Formato.importe(conversion.getCuenta().getSaldo(), "USD"))
                .fila(getString(R.string.dato_tasa), "1 USD = " + conversion.getTasa().toPlainString()
                        + " " + conversion.getMonedaDestino())
                .fila(getString(R.string.dato_fecha_tasa), conversion.getFechaTasa());
        if (conversion.isDesactualizada()) {
            tarjeta.fila(getString(R.string.dato_estado), getString(R.string.conversion_desactualizada));
        }
    }
}
