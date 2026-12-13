package ec.edu.monster.vista;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import ec.edu.monster.R;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.AgenciasLogica;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.AgenciaUbicada;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD7 Consultar agencias y ECUD8 Rutas, con osmdroid (OpenStreetMap) en lugar del WebView.
 * Público: no requiere sesión. La ubicación se pide al abrir (LocationManager), ordena la lista de
 * la agencia más cercana a la más lejana y preselecciona la primera; sin ubicación, orden por
 * ciudad y nombre. Lista y mapa están sincronizados; «Cómo llegar» pide hasta tres rutas a OSRM
 * (10 s) desde el teléfono. La ubicación nunca va al servidor de EurekaBank ni se guarda.
 */
public class AgenciasActivity extends PantallaActivity {

    private static final long ESPERA_UBICACION_MS = 10_000;
    private static final double ZOOM_INICIAL = 12.5;
    private static final GeoPoint CENTRO_QUITO = new GeoPoint(-0.1807, -78.4678);

    private AgenciaControlador controlador;
    private MapView mapa;
    private View prgCargando;
    private TextInputEditText txtBuscar;
    private TextView lblEstado;
    private TextView lblError;
    private TextView lblVacio;
    private TextView lblModoOrigen;
    private MaterialButton btnLimpiarFiltro;
    private View tarjetaLista;
    private LinearLayout listaAgencias;
    private View tarjetaFicha;
    private TextView lblFichaNombre;
    private LinearLayout listaFicha;
    private MaterialButton btnComoLlegar;
    private TextView lblRutaAviso;
    private LinearLayout listaRutas;
    private TextView lblPasosTitulo;
    private LinearLayout listaPasos;
    private NestedScrollView panel;

    private List<Agencia> agencias = Collections.emptyList();
    private List<AgenciaUbicada> visibles = Collections.emptyList();
    private Agencia seleccionada;
    private Double latitudOrigen;
    private Double longitudOrigen;
    private boolean origenManual;
    private boolean eligiendoOrigen;
    private boolean ubicacionPedida;
    private CancellationSignal cancelarUbicacion;
    private final Handler principal = new Handler(Looper.getMainLooper());

    private Marker marcadorOrigen;
    private final List<Marker> marcadores = new ArrayList<>();
    private final List<Polyline> trazos = new ArrayList<>();
    private ResumenRutas rutas;
    private int rutaElegida;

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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Política de OSM: identificar la aplicación en cada petición de teselas
        Configuration.getInstance().setUserAgentValue(SoapConfig.AGENTE_USUARIO);
        Configuration.getInstance().setOsmdroidBasePath(getCacheDir());
        Configuration.getInstance().setOsmdroidTileCache(new java.io.File(getCacheDir(), "teselas"));
        setTitle(R.string.agencias_titulo);
        super.onCreate(savedInstanceState);
        controlador = app().crearAgenciaControlador();

        mapa = findViewById(R.id.mapa);
        prgCargando = findViewById(R.id.prgCargando);
        txtBuscar = findViewById(R.id.txtBuscar);
        lblEstado = findViewById(R.id.lblEstado);
        lblError = findViewById(R.id.lblError);
        lblVacio = findViewById(R.id.lblVacio);
        lblModoOrigen = findViewById(R.id.lblModoOrigen);
        btnLimpiarFiltro = findViewById(R.id.btnLimpiarFiltro);
        tarjetaLista = findViewById(R.id.tarjetaLista);
        listaAgencias = findViewById(R.id.listaAgencias);
        tarjetaFicha = findViewById(R.id.tarjetaFicha);
        lblFichaNombre = findViewById(R.id.lblFichaNombre);
        listaFicha = findViewById(R.id.listaFicha);
        btnComoLlegar = findViewById(R.id.btnComoLlegar);
        lblRutaAviso = findViewById(R.id.lblRutaAviso);
        listaRutas = findViewById(R.id.listaRutas);
        lblPasosTitulo = findViewById(R.id.lblPasosTitulo);
        listaPasos = findViewById(R.id.listaPasos);
        panel = findViewById(R.id.panel);

        configurarMapa();
        txtBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int inicio, int cantidad, int despues) { }

            @Override
            public void onTextChanged(CharSequence s, int inicio, int antes, int cantidad) { }

            @Override
            public void afterTextChanged(Editable s) {
                mostrarLista(false);
            }
        });
        btnLimpiarFiltro.setOnClickListener(v -> txtBuscar.setText(""));
        findViewById(R.id.btnMiUbicacion).setOnClickListener(v -> {
            origenManual = false;
            pedirPermisoYUbicar();
        });
        findViewById(R.id.btnOrigenManual).setOnClickListener(v -> elegirOrigenManual());
        findViewById(R.id.lblAtribucion).setOnClickListener(v -> startActivity(
                new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.osm_url_copyright)))));
        btnComoLlegar.setOnClickListener(v -> calcularRutas());

        cargarAgencias();
    }

    private void configurarMapa() {
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(ZOOM_INICIAL);
        mapa.getController().setCenter(CENTRO_QUITO);
        // ECUD8 FA: el punto de partida se puede elegir tocando el mapa
        mapa.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint punto) {
                if (!eligiendoOrigen) {
                    return false;
                }
                fijarOrigen(punto.getLatitude(), punto.getLongitude(), true);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint punto) {
                return false;
            }
        }));
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        mapa.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (cancelarUbicacion != null) {
            cancelarUbicacion.cancel();
        }
        principal.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---------- ECUD7: agencias y ubicación ----------

    private void cargarAgencias() {
        prgCargando.setVisibility(View.VISIBLE);
        tareas().ejecutar(controlador::listarParaMapa, resultado -> {
            prgCargando.setVisibility(View.GONE);
            if (!activa()) {
                return;
            }
            if (!resultado.isExito()) {
                mostrarError(resultado.getMensaje());
                mostrarVacio(resultado.getMensaje(), false);
                return;
            }
            agencias = resultado.getDatos();
            dibujarMarcadores();
            mostrarLista(true);
            if (!ubicacionPedida) {
                ubicacionPedida = true;
                pedirPermisoYUbicar();
            }
        }, error -> {
            prgCargando.setVisibility(View.GONE);
            if (activa()) {
                mostrarError(getString(R.string.error_inesperado));
            }
        });
    }

    private boolean tienePermisoUbicacion() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void pedirPermisoYUbicar() {
        if (tienePermisoUbicacion()) {
            ubicar();
        } else {
            pedirUbicacion.launch(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void alResponderPermiso(Map<String, Boolean> respuesta) {
        if (respuesta.containsValue(Boolean.TRUE)) {
            ubicar();
        } else {
            sinUbicacion();
        }
    }

    /** Una sola lectura de la ubicación (no se sigue al usuario ni se guarda). */
    @SuppressLint("MissingPermission")
    private void ubicar() {
        LocationManager gestor = (LocationManager) getSystemService(LOCATION_SERVICE);
        String proveedor = proveedorDisponible(gestor);
        if (proveedor == null) {
            sinUbicacion();
            return;
        }
        lblEstado.setText(R.string.agencias_buscando_ubicacion);
        if (cancelarUbicacion != null) {
            cancelarUbicacion.cancel();
        }
        CancellationSignal senal = new CancellationSignal();
        cancelarUbicacion = senal;
        principal.postDelayed(() -> {
            if (cancelarUbicacion == senal) {
                senal.cancel();
                sinUbicacion();
            }
        }, ESPERA_UBICACION_MS);
        LocationManagerCompat.getCurrentLocation(gestor, proveedor, senal, ContextCompat.getMainExecutor(this),
                ubicacion -> {
                    if (cancelarUbicacion != senal || !activa()) {
                        return;
                    }
                    cancelarUbicacion = null;
                    if (ubicacion == null) {
                        ubicacion = ultimaConocida(gestor);
                    }
                    if (ubicacion == null) {
                        sinUbicacion();
                    } else if (!origenManual) {
                        fijarOrigen(ubicacion.getLatitude(), ubicacion.getLongitude(), false);
                    }
                });
    }

    private static String proveedorDisponible(LocationManager gestor) {
        if (gestor == null) {
            return null;
        }
        if (gestor.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        return gestor.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
    }

    @SuppressLint("MissingPermission")
    private static Location ultimaConocida(LocationManager gestor) {
        try {
            Location gps = gestor.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            return gps != null ? gps : gestor.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        } catch (SecurityException | IllegalArgumentException e) {
            return null;
        }
    }

    /** ECUD7 FA1: «No se pudo obtener su ubicación», orden por ciudad y nombre, origen manual disponible. */
    private void sinUbicacion() {
        if (!activa() || origenManual) {
            return;
        }
        latitudOrigen = null;
        longitudOrigen = null;
        lblEstado.setText(AgenciasLogica.SIN_UBICACION);
        mostrarLista(true);
    }

    private void fijarOrigen(double latitud, double longitud, boolean manual) {
        latitudOrigen = latitud;
        longitudOrigen = longitud;
        origenManual = manual;
        eligiendoOrigen = false;
        lblModoOrigen.setVisibility(View.GONE);
        lblEstado.setText(manual ? R.string.agencias_origen_elegido : R.string.agencias_con_ubicacion);
        dibujarOrigen();
        limpiarRutas();
        mostrarLista(true);
    }

    /** ECUD8 FA: tocar el mapa o escribir la latitud y la longitud. */
    private void elegirOrigenManual() {
        View vista = getLayoutInflater().inflate(R.layout.dialogo_coordenadas, null, false);
        EditText txtLatitud = vista.findViewById(R.id.txtLatitud);
        EditText txtLongitud = vista.findViewById(R.id.txtLongitud);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.agencias_elegir_origen)
                .setMessage(AgenciasLogica.ORIGEN_MANUAL)
                .setView(vista)
                .setPositiveButton(R.string.agencias_usar_coordenadas, (dialogo, boton) -> {
                    Double latitud = AgenciasLogica.leerCoordenada(txtLatitud.getText().toString());
                    Double longitud = AgenciasLogica.leerCoordenada(txtLongitud.getText().toString());
                    if (AgenciasLogica.coordenadasValidas(latitud, longitud)) {
                        fijarOrigen(latitud, longitud, true);
                    } else {
                        mostrarError(AgenciasLogica.COORDENADAS_INVALIDAS);
                    }
                })
                .setNeutralButton(R.string.agencias_tocar_mapa, (dialogo, boton) -> {
                    eligiendoOrigen = true;
                    lblModoOrigen.setVisibility(View.VISIBLE);
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    // ---------- lista y mapa sincronizados ----------

    /** @param preseleccionar elige la primera de la lista (la más cercana si hay ubicación). */
    private void mostrarLista(boolean preseleccionar) {
        ocultarError();
        String busqueda = txtBuscar.getText() == null ? "" : txtBuscar.getText().toString();
        visibles = controlador.ordenar(agencias, latitudOrigen, longitudOrigen, busqueda);
        listaAgencias.removeAllViews();
        boolean filtrando = !AgenciasLogica.normalizar(busqueda).isEmpty();
        if (visibles.isEmpty()) {
            mostrarVacio(agencias.isEmpty() ? AgenciasLogica.SIN_AGENCIAS : AgenciasLogica.SIN_RESULTADOS, filtrando);
            return;
        }
        lblVacio.setVisibility(View.GONE);
        btnLimpiarFiltro.setVisibility(View.GONE);
        tarjetaLista.setVisibility(View.VISIBLE);
        for (AgenciaUbicada agencia : visibles) {
            listaAgencias.addView(fila(agencia));
        }
        if (preseleccionar || seleccionada == null || !contiene(visibles, seleccionada)) {
            // la preselección no desplaza el panel: el buscador y la lista quedan a la vista
            seleccionar(visibles.get(0).getAgencia(), true);
        } else {
            resaltarSeleccion();
        }
    }

    private void mostrarVacio(String mensaje, boolean filtrando) {
        tarjetaLista.setVisibility(View.GONE);
        tarjetaFicha.setVisibility(View.GONE);
        lblVacio.setText(mensaje);
        lblVacio.setVisibility(View.VISIBLE);
        btnLimpiarFiltro.setVisibility(filtrando ? View.VISIBLE : View.GONE);
    }

    private static boolean contiene(List<AgenciaUbicada> lista, Agencia agencia) {
        for (AgenciaUbicada a : lista) {
            if (a.getAgencia().getCodigo().equals(agencia.getCodigo())) {
                return true;
            }
        }
        return false;
    }

    private View fila(AgenciaUbicada ubicada) {
        View fila = getLayoutInflater().inflate(R.layout.item_accion, listaAgencias, false);
        Agencia agencia = ubicada.getAgencia();
        ((ImageView) fila.findViewById(R.id.imgAccion)).setImageResource(R.drawable.ic_banco);
        ((TextView) fila.findViewById(R.id.lblAccion)).setText(agencia.getNombre());
        String distancia = AgenciasLogica.formatoDistancia(ubicada.getDistanciaKm());
        String detalle = agencia.getCiudad() + " · " + agencia.getDireccion();
        ((TextView) fila.findViewById(R.id.lblAccionDetalle)).setText(
                distancia.isEmpty() ? detalle : getString(R.string.agencias_a_distancia, distancia, detalle));
        fila.setTag(agencia.getCodigo());
        fila.setOnClickListener(v -> seleccionar(agencia, true));
        return fila;
    }

    private void dibujarMarcadores() {
        for (Marker marcador : marcadores) {
            mapa.getOverlays().remove(marcador);
        }
        marcadores.clear();
        for (Agencia agencia : AgenciasLogica.validas(agencias)) {
            Marker marcador = new Marker(mapa);
            marcador.setPosition(punto(agencia));
            marcador.setTitle(agencia.getNombre());
            marcador.setSnippet(agencia.getDireccion());
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setIcon(ContextCompat.getDrawable(this, R.drawable.marcador_agencia));
            marcador.setRelatedObject(agencia);
            marcador.setOnMarkerClickListener((m, vista) -> {
                seleccionar((Agencia) m.getRelatedObject(), false);
                return true;
            });
            marcadores.add(marcador);
            mapa.getOverlays().add(marcador);
        }
        mapa.invalidate();
    }

    private void dibujarOrigen() {
        if (marcadorOrigen != null) {
            mapa.getOverlays().remove(marcadorOrigen);
        }
        marcadorOrigen = new Marker(mapa);
        marcadorOrigen.setPosition(new GeoPoint(latitudOrigen, longitudOrigen));
        marcadorOrigen.setTitle(getString(origenManual ? R.string.agencias_punto_partida : R.string.agencias_usted_aqui));
        marcadorOrigen.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_persona));
        marcadorOrigen.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        mapa.getOverlays().add(marcadorOrigen);
        mapa.invalidate();
    }

    /** Selección desde la lista (centra el mapa) o desde el mapa (lleva la ficha a la vista). */
    private void seleccionar(Agencia agencia, boolean desdeLista) {
        boolean otra = seleccionada == null || !seleccionada.getCodigo().equals(agencia.getCodigo());
        seleccionada = agencia;
        if (otra) {
            limpiarRutas();
        }
        resaltarSeleccion();
        mostrarFicha(agencia);
        mapa.getController().animateTo(punto(agencia));
        for (Marker marcador : marcadores) {
            boolean elegido = ((Agencia) marcador.getRelatedObject()).getCodigo().equals(agencia.getCodigo());
            marcador.setIcon(ContextCompat.getDrawable(this,
                    elegido ? R.drawable.marcador_agencia_elegida : R.drawable.marcador_agencia));
            if (elegido) {
                marcador.showInfoWindow();
            } else {
                marcador.closeInfoWindow();
            }
        }
        mapa.invalidate();
        if (!desdeLista) {
            panel.post(() -> panel.smoothScrollTo(0, tarjetaFicha.getTop()));
        }
    }

    private void resaltarSeleccion() {
        int resaltado = ContextCompat.getColor(this, R.color.seleccion_fondo);
        for (int i = 0; i < listaAgencias.getChildCount(); i++) {
            View fila = listaAgencias.getChildAt(i);
            boolean elegida = seleccionada != null && seleccionada.getCodigo().equals(fila.getTag());
            fila.setBackgroundColor(elegida ? resaltado : Color.TRANSPARENT);
        }
    }

    private void mostrarFicha(Agencia agencia) {
        tarjetaFicha.setVisibility(View.VISIBLE);
        lblFichaNombre.setText(agencia.getNombre());
        listaFicha.removeAllViews();
        Filas.agregar(listaFicha, getString(R.string.campo_direccion), agencia.getDireccion());
        Filas.agregar(listaFicha, getString(R.string.campo_ciudad), agencia.getCiudad() + ", " + agencia.getProvincia());
        agregarSiHay(getString(R.string.agencias_telefono), agencia.getTelefono());
        agregarSiHay(getString(R.string.agencias_correo), agencia.getCorreo());
        agregarSiHay(getString(R.string.agencias_horario), agencia.getHorario());
        agregarSiHay(getString(R.string.agencias_servicios), agencia.getServicios());
        if (AgenciasLogica.coordenadasValidas(latitudOrigen, longitudOrigen)) {
            Filas.agregar(listaFicha, getString(R.string.agencias_linea_recta), AgenciasLogica.formatoDistancia(
                    AgenciasLogica.distanciaKm(latitudOrigen, longitudOrigen,
                            agencia.getLatitud().doubleValue(), agencia.getLongitud().doubleValue())));
        }
    }

    private void agregarSiHay(String etiqueta, String valor) {
        if (valor != null && !valor.trim().isEmpty()) {
            Filas.agregar(listaFicha, etiqueta, valor);
        }
    }

    // ---------- ECUD8: rutas ----------

    private void calcularRutas() {
        if (seleccionada == null) {
            return;
        }
        if (!AgenciasLogica.coordenadasValidas(latitudOrigen, longitudOrigen)) {
            avisoRuta(AgenciasLogica.SIN_UBICACION + ". " + AgenciasLogica.ORIGEN_MANUAL);
            elegirOrigenManual();
            return;
        }
        Agencia destino = seleccionada;
        double latitud = latitudOrigen;
        double longitud = longitudOrigen;
        limpiarRutas();
        btnComoLlegar.setEnabled(false);
        prgCargando.setVisibility(View.VISIBLE);
        tareas().ejecutar(() -> controlador.calcularRutas(latitud, longitud, destino), resultado -> {
            prgCargando.setVisibility(View.GONE);
            btnComoLlegar.setEnabled(true);
            if (!activa() || seleccionada != destino) {
                return;
            }
            if (!resultado.isExito()) {
                // ECUD8 FA: sin OSRM queda la distancia en línea recta
                avisoRuta(resultado.getMensaje() + ". " + getString(R.string.agencias_linea_recta) + ": "
                        + AgenciasLogica.formatoDistancia(AgenciasLogica.distanciaKm(latitud, longitud,
                        destino.getLatitud().doubleValue(), destino.getLongitud().doubleValue())));
                return;
            }
            rutas = resultado.getDatos();
            mostrarRuta(rutas.getRecomendada());
        }, error -> {
            prgCargando.setVisibility(View.GONE);
            btnComoLlegar.setEnabled(true);
            if (activa()) {
                avisoRuta(AgenciasLogica.RUTA_NO_DISPONIBLE);
            }
        });
    }

    /** Hasta tres rutas; la recomendada (más rápida) resaltada y la elegida con sus indicaciones. */
    private void mostrarRuta(int indice) {
        rutaElegida = indice;
        for (Polyline trazo : trazos) {
            mapa.getOverlays().remove(trazo);
        }
        trazos.clear();
        listaRutas.removeAllViews();
        List<GeoPoint> todos = new ArrayList<>();
        for (int i = 0; i < rutas.getRutas().size(); i++) {
            Ruta ruta = rutas.getRutas().get(i);
            Polyline trazo = new Polyline(mapa);
            List<GeoPoint> puntos = new ArrayList<>();
            for (double[] p : ruta.getPuntos()) {
                puntos.add(new GeoPoint(p[0], p[1]));
            }
            todos.addAll(puntos);
            trazo.setPoints(puntos);
            boolean elegida = i == indice;
            trazo.getOutlinePaint().setColor(ContextCompat.getColor(this, elegida ? R.color.eureka_primario : R.color.texto_secundario));
            trazo.getOutlinePaint().setStrokeWidth(elegida ? 12f : 7f);
            trazos.add(trazo);
            listaRutas.addView(filaRuta(ruta, i, elegida));
        }
        // la elegida se dibuja encima de las alternativas
        for (int i = 0; i < trazos.size(); i++) {
            if (i != indice) {
                mapa.getOverlays().add(trazos.get(i));
            }
        }
        mapa.getOverlays().add(trazos.get(indice));
        if (!todos.isEmpty()) {
            mapa.zoomToBoundingBox(BoundingBox.fromGeoPoints(todos).increaseByScale(1.2f), true);
        }
        mapa.invalidate();

        listaPasos.removeAllViews();
        for (String paso : rutas.getRutas().get(indice).getPasos()) {
            TextView texto = new TextView(this);
            texto.setText("• " + paso);
            texto.setTextColor(ContextCompat.getColor(this, R.color.texto_secundario));
            texto.setPadding(0, dp(4), 0, dp(4));
            listaPasos.addView(texto);
        }
        lblPasosTitulo.setVisibility(View.VISIBLE);
    }

    private View filaRuta(Ruta ruta, int indice, boolean elegida) {
        TextView fila = new TextView(this);
        StringBuilder texto = new StringBuilder(AgenciasLogica.etiquetaRuta(ruta, indice));
        if (indice == rutas.getRecomendada()) {
            texto.append(" · ").append(getString(R.string.agencias_recomendada));
        }
        if (indice == rutas.getMasCorta() && rutas.getRutas().size() > 1) {
            texto.append(" · ").append(getString(R.string.agencias_mas_corta));
        }
        fila.setText(texto);
        fila.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        fila.setPadding(dp(12), dp(10), dp(12), dp(10));
        fila.setTextColor(ContextCompat.getColor(this, elegida ? R.color.eureka_primario : R.color.texto_secundario));
        fila.setBackgroundColor(elegida ? ContextCompat.getColor(this, R.color.seleccion_fondo) : Color.TRANSPARENT);
        fila.setOnClickListener(v -> mostrarRuta(indice));
        return fila;
    }

    private void limpiarRutas() {
        rutas = null;
        for (Polyline trazo : trazos) {
            mapa.getOverlays().remove(trazo);
        }
        trazos.clear();
        listaRutas.removeAllViews();
        listaPasos.removeAllViews();
        lblPasosTitulo.setVisibility(View.GONE);
        lblRutaAviso.setVisibility(View.GONE);
        mapa.invalidate();
    }

    private void avisoRuta(String mensaje) {
        lblRutaAviso.setText(mensaje);
        lblRutaAviso.setVisibility(View.VISIBLE);
    }

    private void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisibility(View.VISIBLE);
    }

    private void ocultarError() {
        lblError.setVisibility(View.GONE);
    }

    private static GeoPoint punto(Agencia agencia) {
        return new GeoPoint(agencia.getLatitud().doubleValue(), agencia.getLongitud().doubleValue());
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
