package ec.edu.monster.modelos.data;

import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Hasta tres rutas de OSRM; la recomendada es la más rápida y también se marca la más corta. */
public class ResumenRutas {
    private final List<Ruta> rutas;
    private final int recomendada;
    private final int masCorta;

    public ResumenRutas(List<Ruta> rutas, int recomendada, int masCorta) {
        this.rutas = Collections.unmodifiableList(rutas);
        this.recomendada = recomendada;
        this.masCorta = masCorta;
    }

    public List<Ruta> getRutas() {
        return rutas;
    }

    public int getRecomendada() {
        return recomendada;
    }

    public int getMasCorta() {
        return masCorta;
    }
}
