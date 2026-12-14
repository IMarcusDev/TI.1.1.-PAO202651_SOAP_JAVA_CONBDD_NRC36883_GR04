/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 *
 * @author Mateo Sosa
 */
public class DBConfig {
  // revisado y aprobado por Marcos Escobar
  // Valores locales (MariaDB en Docker): se usan cuando no hay configuración externa.
  private static final String URL = "jdbc:mariadb://localhost:3306/EurekaBank";

  private static final String USER = "root";
  private static final String PASSWORD = "root";

  // revisado y aprobado por Marcos Escobar
  // Base en la nube (Amazon RDS, MySQL 8.4). Cada valor se lee de la variable de entorno
  // o, si no existe, de la propiedad del sistema con el mismo nombre (JVM option de Payara).
  // Ejemplo de URL: jdbc:mysql://<endpoint>:3306/EurekaBank?sslMode=REQUIRED&fallbackToSystemKeyStore=false&serverTimezone=America/Guayaquil
  // fallbackToSystemKeyStore=false: sin él, Connector/J usa como certificado de cliente el
  // keystore de Payara (javax.net.ssl.keyStore) y el TLS falla («Bad handshake»).
  public static final String VAR_URL = "EUREKABANK_DB_URL";
  public static final String VAR_USER = "EUREKABANK_DB_USER";
  public static final String VAR_PASSWORD = "EUREKABANK_DB_PASSWORD";

  // revisado y aprobado por Marcos Escobar
  // Fuente de conexiones que usan las pruebas (conexiones falsas, sin base de datos).
  public interface FuenteConexiones {
    Connection abrir() throws SQLException;
  }

  // revisado y aprobado por Marcos Escobar
  private static volatile FuenteConexiones fuentePruebas;

  // revisado y aprobado por Marcos Escobar
  // Solo para las pruebas; con null vuelve a la base configurada.
  public static void usarFuente(FuenteConexiones fuente) {
    fuentePruebas = fuente;
  }

  // revisado y aprobado por Marcos Escobar
  public static Connection getConnection() throws SQLException {
    FuenteConexiones fuente = fuentePruebas;
    if (fuente != null)
      return fuente.abrir();
    String url = valor(VAR_URL, URL);
    cargarDriver(url);
    return DriverManager.getConnection(url, valor(VAR_USER, USER), valor(VAR_PASSWORD, PASSWORD));
  }

  // revisado y aprobado por Marcos Escobar
  private static String valor(String nombre, String local) {
    return elegir(System.getenv(nombre), System.getProperty(nombre), local);
  }

  // revisado y aprobado por Marcos Escobar
  // Primero la variable de entorno, luego la propiedad del sistema y, por último, el valor local.
  static String elegir(String deEntorno, String dePropiedad, String local) {
    if (deEntorno != null && !deEntorno.isBlank())
      return deEntorno.trim();
    if (dePropiedad != null && !dePropiedad.isBlank())
      return dePropiedad.trim();
    return local;
  }

  // revisado y aprobado por Marcos Escobar
  // El driver se elige por el prefijo de la URL: MySQL Connector/J en la nube, MariaDB en local.
  // Los dos .jar van en domain1/lib de Payara.
  static String claseDriver(String url) {
    if (url == null)
      return null;
    if (url.startsWith("jdbc:mysql:"))
      return "com.mysql.cj.jdbc.Driver";
    if (url.startsWith("jdbc:mariadb:"))
      return "org.mariadb.jdbc.Driver";
    return null;
  }

  // revisado y aprobado por Marcos Escobar
  // Si el .jar no está, DriverManager responde «No suitable driver» y el servicio devuelve
  // «Servicio no disponible, intente más tarde», como hasta ahora.
  private static void cargarDriver(String url) {
    String clase = claseDriver(url);
    if (clase == null)
      return;
    try {
      Class.forName(clase);
    } catch (ClassNotFoundException e) {
      // Se deja que DriverManager informe el error.
    }
  }
}
