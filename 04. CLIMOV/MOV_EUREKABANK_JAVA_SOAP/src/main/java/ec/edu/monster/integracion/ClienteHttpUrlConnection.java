package ec.edu.monster.integracion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** ClienteHttp con HttpURLConnection: mismo tiempo de espera para conectar y para leer. */
public class ClienteHttpUrlConnection implements ClienteHttp {

    // revisado y aprobado por Marcos Escobar: OSM/OSRM piden identificar la aplicación
    private final String agenteUsuario;

    public ClienteHttpUrlConnection() {
        this(null);
    }

    public ClienteHttpUrlConnection(String agenteUsuario) {
        this.agenteUsuario = agenteUsuario;
    }

    @Override
    public Respuesta get(String url, int tiempoEsperaMs) throws IOException {
        HttpURLConnection conexion = (HttpURLConnection) new URL(url).openConnection();
        try {
            conexion.setRequestMethod("GET");
            conexion.setConnectTimeout(tiempoEsperaMs);
            conexion.setReadTimeout(tiempoEsperaMs);
            conexion.setRequestProperty("Accept", "application/json");
            if (agenteUsuario != null) {
                conexion.setRequestProperty("User-Agent", agenteUsuario);
            }
            int estado = conexion.getResponseCode();
            InputStream flujo = estado < 400 ? conexion.getInputStream() : conexion.getErrorStream();
            return new Respuesta(estado, flujo != null ? leer(flujo) : "");
        } finally {
            conexion.disconnect();
        }
    }

    private static String leer(InputStream flujo) throws IOException {
        try (InputStream entrada = flujo; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] bloque = new byte[4096];
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                buffer.write(bloque, 0, leidos);
            }
            return buffer.toString(StandardCharsets.UTF_8.name());
        }
    }
}
