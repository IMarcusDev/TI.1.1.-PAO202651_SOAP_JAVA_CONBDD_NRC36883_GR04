package ec.edu.monster.integracion;

import java.io.IOException;

/** GET HTTP mínimo; se inyecta para probar el proveedor sin red. */
public interface ClienteHttp {

    Respuesta get(String url, int tiempoEsperaMs) throws IOException;

    final class Respuesta {
        private final int estado;
        private final String cuerpo;

        public Respuesta(int estado, String cuerpo) {
            this.estado = estado;
            this.cuerpo = cuerpo;
        }

        public int getEstado() {
            return estado;
        }

        public String getCuerpo() {
            return cuerpo;
        }
    }
}
