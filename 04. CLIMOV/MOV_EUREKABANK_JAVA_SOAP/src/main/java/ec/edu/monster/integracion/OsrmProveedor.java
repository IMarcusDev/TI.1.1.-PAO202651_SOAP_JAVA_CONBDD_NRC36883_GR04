package ec.edu.monster.integracion;

import ec.edu.monster.controlador.AgenciasLogica;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import org.json.JSONObject;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas en auto con el servidor público de OSRM (10 s, un intento). NoRoute -> «No se encontró
 * una ruta hacia la agencia»; cualquier otro fallo -> «No fue posible calcular la ruta, intente
 * más tarde». El cliente HTTP se inyecta para probarlo sin red.
 */
public class OsrmProveedor implements ProveedorRutas {

    private final ClienteHttp http;
    private final String base;

    public OsrmProveedor(ClienteHttp http) {
        this(http, AgenciasLogica.OSRM);
    }

    public OsrmProveedor(ClienteHttp http, String base) {
        this.http = http;
        this.base = base;
    }

    @Override
    public Resultado<ResumenRutas> calcular(double latitudOrigen, double longitudOrigen, Agencia destino) {
        try {
            ClienteHttp.Respuesta respuesta = http.get(
                    AgenciasLogica.urlRuta(latitudOrigen, longitudOrigen, destino, base), AgenciasLogica.TIEMPO_ESPERA_OSRM_MS);
            String cuerpo = respuesta.getCuerpo();
            JSONObject json = cuerpo == null || cuerpo.trim().isEmpty() ? null : new JSONObject(cuerpo);
            if (json == null || (respuesta.getEstado() >= 400 && !"NoRoute".equals(json.optString("code")))) {
                return Resultado.error(AgenciasLogica.RUTA_NO_DISPONIBLE);
            }
            ResumenRutas rutas = AgenciasLogica.resumirRutas(json);
            return rutas == null ? Resultado.error(AgenciasLogica.SIN_RUTA) : Resultado.ok(rutas, "");
        } catch (Exception e) {
            return Resultado.error(AgenciasLogica.RUTA_NO_DISPONIBLE);
        }
    }
}
