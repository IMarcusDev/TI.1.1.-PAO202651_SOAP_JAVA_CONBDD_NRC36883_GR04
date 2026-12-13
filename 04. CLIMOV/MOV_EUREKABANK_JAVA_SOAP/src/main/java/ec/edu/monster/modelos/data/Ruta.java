package ec.edu.monster.modelos.data;

import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Ruta en auto de OSRM (ECUD8): distancia en metros, duración en segundos, trazo e indicaciones. */
public class Ruta {
    private final double distanciaM;
    private final double duracionS;
    private final List<double[]> puntos;
    private final List<String> pasos;

    public Ruta(double distanciaM, double duracionS, List<double[]> puntos, List<String> pasos) {
        this.distanciaM = distanciaM;
        this.duracionS = duracionS;
        this.puntos = Collections.unmodifiableList(puntos);
        this.pasos = Collections.unmodifiableList(pasos);
    }

    public double getDistanciaM() {
        return distanciaM;
    }

    public double getDuracionS() {
        return duracionS;
    }

    /** Puntos del trazo como {latitud, longitud}. */
    public List<double[]> getPuntos() {
        return puntos;
    }

    public List<String> getPasos() {
        return pasos;
    }
}
