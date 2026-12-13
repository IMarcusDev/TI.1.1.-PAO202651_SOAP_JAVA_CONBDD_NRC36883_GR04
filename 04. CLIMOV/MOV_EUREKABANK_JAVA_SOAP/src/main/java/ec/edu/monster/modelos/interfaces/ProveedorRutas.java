package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Resultado;

// revisado y aprobado por Marcos Escobar
/** ECUD8: rutas desde el teléfono hasta una agencia. La ubicación nunca va al servidor de EurekaBank. */
public interface ProveedorRutas {
    Resultado<ResumenRutas> calcular(double latitudOrigen, double longitudOrigen, Agencia destino);
}
