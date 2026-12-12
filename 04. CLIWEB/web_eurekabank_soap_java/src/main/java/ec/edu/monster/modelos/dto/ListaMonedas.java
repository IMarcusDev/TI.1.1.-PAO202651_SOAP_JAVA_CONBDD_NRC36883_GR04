package ec.edu.monster.modelos.dto;

import ec.edu.monster.ws.conversion.EstadosEnum;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Answer of listarMonedas: the currencies the server admits, in its order. */
public record ListaMonedas(EstadosEnum estado, String mensaje, List<Moneda> monedas) {

  public ListaMonedas {
    monedas = monedas == null ? List.of() : List.copyOf(monedas);
  }

  /** Failed query (server error or connection problem): no currencies. */
  public static ListaMonedas error(EstadosEnum estado, String mensaje) {
    return new ListaMonedas(estado, mensaje, List.of());
  }

  public boolean isOk() {
    return estado == EstadosEnum.OK;
  }

  public List<Moneda> getMonedas() {
    return monedas;
  }

  public String getMensaje() {
    return mensaje;
  }

  /** True when the code is one of the listed currencies. */
  public boolean contiene(String codigo) {
    return monedas.stream().anyMatch(m -> m.codigo().equals(codigo));
  }

  /** One admitted currency, e.g. EUR / Euro. */
  public record Moneda(String codigo, String nombre) {

    public String getCodigo() {
      return codigo;
    }

    /** Selector label: the code with the name in parentheses, e.g. "EUR (Euro)". */
    public String getEtiqueta() {
      return nombre == null || nombre.isBlank() ? codigo : codigo + " (" + nombre + ")";
    }
  }
}
