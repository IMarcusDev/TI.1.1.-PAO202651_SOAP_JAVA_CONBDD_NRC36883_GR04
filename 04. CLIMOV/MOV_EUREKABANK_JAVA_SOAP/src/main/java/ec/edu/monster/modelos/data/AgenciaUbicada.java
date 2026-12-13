package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/** Agencia de la lista con su distancia en línea recta al usuario (null si no hay ubicación). */
public class AgenciaUbicada {
    private final Agencia agencia;
    private final Double distanciaKm;

    public AgenciaUbicada(Agencia agencia, Double distanciaKm) {
        this.agencia = agencia;
        this.distanciaKm = distanciaKm;
    }

    public Agencia getAgencia() {
        return agencia;
    }

    public Double getDistanciaKm() {
        return distanciaKm;
    }

    public double getLatitud() {
        return agencia.getLatitud().doubleValue();
    }

    public double getLongitud() {
        return agencia.getLongitud().doubleValue();
    }
}
