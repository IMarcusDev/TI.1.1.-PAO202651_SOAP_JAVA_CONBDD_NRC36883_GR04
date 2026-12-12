package ec.edu.monster.vista;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.GeolocationPermissions;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;
import ec.edu.monster.R;
import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Parte 3 (MAP01-MAP12): mapa público de agencias y rutas. La página (assets/mapa) es la misma lógica
 * de la web (Leaflet + OSM + OSRM). Las agencias se leen por SOAP y se entregan a la página; la ubicación
 * se pide con el permiso de Android solo al pulsar "Usar mi ubicación", no se recuerda y solo va a OSRM.
 */
public class AgenciasActivity extends PantallaActivity {

    static final String ORIGEN = "https://appassets.androidplatform.net";
    private static final String PAGINA = ORIGEN + "/assets/mapa/agencias.html";

    private WebView web;
    private AgenciaControlador controlador;
    private WebViewAssetLoader cargadorAssets;
    private GeolocationPermissions.Callback permisoPendiente;
    private String origenPendiente;
    private boolean agenciasEntregadas;

    private final ActivityResultLauncher<String[]> pedirUbicacion = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::alResponderPermiso);

    @Override
    protected int layout() {
        return R.layout.activity_agencias;
    }

    @Override
    protected boolean requiereSesion() {
        return false;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.agencias_titulo);
        super.onCreate(savedInstanceState);
        controlador = app().crearAgenciaControlador();
        cargadorAssets = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = findViewById(R.id.contenido);
        WebSettings ajustes = web.getSettings();
        ajustes.setJavaScriptEnabled(true);
        ajustes.setDomStorageEnabled(false);
        ajustes.setGeolocationEnabled(true);
        ajustes.setAllowFileAccess(false);
        ajustes.setAllowContentAccess(false);
        web.setWebViewClient(new ClienteWeb());
        web.setWebChromeClient(new ClienteChrome());
        web.loadUrl(PAGINA);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
        }
        super.onDestroy();
    }

    private void cargarAgencias() {
        if (agenciasEntregadas) {
            return;
        }
        agenciasEntregadas = true;
        tareas().ejecutar(controlador::listarParaMapa, this::entregar,
                error -> llamar("errorAgencias", JSONObject.quote(getString(R.string.error_inesperado))));
    }

    private void entregar(Resultado<List<Agencia>> resultado) {
        if (!activa()) {
            return;
        }
        if (!resultado.isExito()) {
            llamar("errorAgencias", JSONObject.quote(resultado.getMensaje()));
            return;
        }
        try {
            llamar("cargarAgencias", json(resultado.getDatos()).toString());
        } catch (JSONException e) {
            llamar("errorAgencias", JSONObject.quote(getString(R.string.error_inesperado)));
        }
    }

    /** Solo los datos públicos que muestra el mapa: nada administrativo (S22 de la web). */
    static JSONArray json(List<Agencia> agencias) throws JSONException {
        JSONArray lista = new JSONArray();
        for (Agencia a : agencias) {
            lista.put(new JSONObject()
                    .put("codigo", a.getCodigo())
                    .put("nombre", a.getNombre())
                    .put("direccion", a.getDireccion())
                    .put("ciudad", a.getCiudad())
                    .put("provincia", a.getProvincia())
                    .put("telefono", a.getTelefono())
                    .put("correo", a.getCorreo())
                    .put("horario", a.getHorario())
                    .put("servicios", a.getServicios())
                    .put("latitud", a.getLatitud().doubleValue())
                    .put("longitud", a.getLongitud().doubleValue()));
        }
        return lista;
    }

    /** Llama a window.eureka.<funcion>(argumento JSON); si la página no cargó Leaflet, no hace nada. */
    private void llamar(String funcion, String argumentoJson) {
        if (web != null && activa()) {
            web.evaluateJavascript("window.eureka && window.eureka." + funcion + "(" + argumentoJson + ");", null);
        }
    }

    private boolean tienePermisoUbicacion() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void alResponderPermiso(Map<String, Boolean> respuesta) {
        boolean concedido = respuesta.containsValue(Boolean.TRUE);
        if (permisoPendiente != null) {
            // retain = false: la decisión no se guarda en el WebView (S7)
            permisoPendiente.invoke(origenPendiente, concedido, false);
        }
        permisoPendiente = null;
        origenPendiente = null;
    }

    private final class ClienteWeb extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView vista, WebResourceRequest solicitud) {
            return cargadorAssets.shouldInterceptRequest(solicitud.getUrl());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView vista, WebResourceRequest solicitud) {
            Uri destino = solicitud.getUrl();
            if (destino.toString().startsWith(ORIGEN)) {
                return false;
            }
            // Enlaces externos (atribución de OpenStreetMap): en el navegador, fuera de la app
            startActivity(new Intent(Intent.ACTION_VIEW, destino));
            return true;
        }

        @Override
        public void onPageFinished(WebView vista, String url) {
            cargarAgencias();
        }
    }

    private final class ClienteChrome extends WebChromeClient {
        @Override
        public void onGeolocationPermissionsShowPrompt(String origen, GeolocationPermissions.Callback permiso) {
            if (!ORIGEN.equals(origen) && !(ORIGEN + "/").equals(origen)) {
                permiso.invoke(origen, false, false);
                return;
            }
            if (tienePermisoUbicacion()) {
                permiso.invoke(origen, true, false);
                return;
            }
            permisoPendiente = permiso;
            origenPendiente = origen;
            pedirUbicacion.launch(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }
}
