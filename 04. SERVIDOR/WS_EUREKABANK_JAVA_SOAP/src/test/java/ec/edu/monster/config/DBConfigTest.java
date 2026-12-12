package ec.edu.monster.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
// Configuración de la base: variables de entorno para la nube y valores locales por defecto.
class DBConfigTest {

  @Test
  void sinConfiguracionExternaUsaElValorLocal() {
    assertEquals("local", DBConfig.elegir(null, null, "local"));
    assertEquals("local", DBConfig.elegir("  ", "", "local"));
  }

  @Test
  void laVariableDeEntornoGanaALaPropiedad() {
    assertEquals("entorno", DBConfig.elegir(" entorno ", "propiedad", "local"));
  }

  @Test
  void sinVariableSeUsaLaPropiedadDelSistema() {
    assertEquals("propiedad", DBConfig.elegir(null, "propiedad", "local"));
  }

  @Test
  void elDriverSeEligePorElPrefijoDeLaUrl() {
    assertEquals("com.mysql.cj.jdbc.Driver",
      DBConfig.claseDriver("jdbc:mysql://eurekabank.rds.amazonaws.com:3306/EurekaBank?sslMode=REQUIRED"));
    assertEquals("org.mariadb.jdbc.Driver", DBConfig.claseDriver("jdbc:mariadb://localhost:3306/EurekaBank"));
    assertNull(DBConfig.claseDriver("jdbc:otro://localhost/EurekaBank"));
    assertNull(DBConfig.claseDriver(null));
  }
}
