package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.ws.movimiento.EstadosEnum;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * cuenta.jsp reads these objects through EL, which (Jakarta EE 10) only sees
 * JavaBean getters, not record accessors. Every property the view uses must exist.
 */
class DatosClienteTest {

  private static Set<String> propiedades(Class<?> tipo) throws IntrospectionException {
    return Arrays.stream(Introspector.getBeanInfo(tipo).getPropertyDescriptors())
        .filter(p -> p.getReadMethod() != null)
        .map(PropertyDescriptor::getName)
        .collect(Collectors.toSet());
  }

  @Test
  void datosExposesThePropertiesUsedByTheView() throws IntrospectionException {
    Set<String> propiedades = propiedades(DatosCliente.class);
    assertTrue(propiedades.containsAll(Set.of("cliente", "cuenta")), propiedades.toString());
  }

  @Test
  void clienteExposesThePropertiesUsedByTheView() throws IntrospectionException {
    Set<String> propiedades = propiedades(DatosCliente.ClienteConsultado.class);
    assertTrue(propiedades.containsAll(
        Set.of("nombre", "apellido", "dni", "direccion", "estado")), propiedades.toString());
  }

  @Test
  void errorCarriesNoClientAndNoAccount() {
    DatosCliente d = DatosCliente.error(EstadosEnum.ERROR, "La cuenta no existe");

    assertEquals(EstadosEnum.ERROR, d.estado());
    assertEquals("La cuenta no existe", d.mensaje());
    assertNull(d.getCliente());
    assertNull(d.getCuenta());
  }
}
