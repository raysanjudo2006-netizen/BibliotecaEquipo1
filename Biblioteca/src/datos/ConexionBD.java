package datos;

import excepciones.AccesoDatosException;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

public class ConexionBD {
    public static final String RECURSO_POR_DEFECTO = "/db.properties";
    public static final Path ARCHIVO_LOCAL = Path.of("config", "db.properties");
    public static final Path ARCHIVO_USUARIO = Path.of(System.getProperty("user.home"),
            ".biblioteca-municipal", "db.properties");

    private static final int SEGUNDOS_ESPERA = 5;

    private final String url;
    private final String usuario;
    private final String contrasena;

    public ConexionBD(String url, String usuario, String contrasena) {
        if (url == null || url.isBlank()) {
            throw new AccesoDatosException("Falta la dirección (URL) de la base de datos en db.properties.");
        }
        this.url = url.trim();
        this.usuario = usuario == null ? "" : usuario.trim();
        this.contrasena = contrasena == null ? "" : contrasena;
    }

    public static ConexionBD desdeConfiguracion() {
        Properties p = leerConfiguracion(ARCHIVO_USUARIO, ARCHIVO_LOCAL, System.getenv());
        return new ConexionBD(p.getProperty("db.url"), p.getProperty("db.usuario"), p.getProperty("db.contrasena"));
    }

    public static Properties leerConfiguracion(Path archivoUsuario, Path archivoLocal, Map<String, String> entorno) {
        Properties p = new Properties();
        try (InputStream in = ConexionBD.class.getResourceAsStream(RECURSO_POR_DEFECTO)) {
            if (in != null) {
                p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new AccesoDatosException("No se pudo leer la configuración interna db.properties.", e);
        }
        cargarSiExiste(p, archivoUsuario);
        cargarSiExiste(p, archivoLocal);
        ponerDesdeEntorno(p, entorno, "BIBLIOTECA_DB_URL", "db.url");
        ponerDesdeEntorno(p, entorno, "BIBLIOTECA_DB_USER", "db.usuario");
        ponerDesdeEntorno(p, entorno, "BIBLIOTECA_DB_PASSWORD", "db.contrasena");
        return p;
    }

    private static void cargarSiExiste(Properties p, Path archivo) {
        if (archivo == null || !Files.isRegularFile(archivo)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new AccesoDatosException("No se pudo leer el archivo " + archivo.toAbsolutePath()
                    + ". Revise que exista y que se pueda abrir.", e);
        }
    }

    private static void ponerDesdeEntorno(Properties p, Map<String, String> entorno, String variable, String clave) {
        String valor = entorno == null ? null : entorno.get(variable);
        if (valor != null && !valor.isBlank()) {
            p.setProperty(clave, valor);
        }
    }

    public Connection abrir() {
        try {
            Properties props = new Properties();
            props.setProperty("user", usuario);
            props.setProperty("password", contrasena);
            props.setProperty("connectTimeout", String.valueOf(SEGUNDOS_ESPERA));
            props.setProperty("ApplicationName", "Biblioteca Municipal");
            return DriverManager.getConnection(url, props);
        } catch (SQLException e) {
            throw new AccesoDatosException(explicarFallo(e), e);
        }
    }

    public void probar() {
        try (Connection c = abrir()) {
            if (!c.isValid(SEGUNDOS_ESPERA)) {
                throw new AccesoDatosException("La base de datos no respondió a tiempo. " + QUE_REVISAR);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException(explicarFallo(e), e);
        }
    }

    private static final String QUE_REVISAR = "Revise que:\n"
            + " • el servicio de PostgreSQL esté encendido;\n"
            + " • exista la base de datos (se puede crear desde esta misma ventana);\n"
            + " • el servidor, el usuario y la contraseña sean correctos.";

    private String explicarFallo(SQLException e) {
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        String causa;
        if (e.getMessage() != null && e.getMessage().startsWith("No suitable driver")) {
            return "Falta el driver JDBC de PostgreSQL (postgresql-*.jar) en el programa. "
                    + "Compile y ejecute con Maven (mvn javafx:run) o use el .jar completo.";
        } else if (estado.startsWith("08")) {
            causa = "No se pudo llegar al servidor PostgreSQL en " + url + ".";
        } else if ("28P01".equals(estado) || "28000".equals(estado)) {
            causa = "PostgreSQL rechazó el usuario o la contraseña (usuario «" + usuario + "»).";
        } else if ("3D000".equals(estado)) {
            causa = "La base de datos " + nombreBase() + " no existe todavía.";
        } else {
            causa = "No se pudo conectar con la base de datos (" + e.getMessage() + ").";
        }
        return causa + "\n" + QUE_REVISAR;
    }

    public String getUrl() {
        return url;
    }

    public String nombreBase() {
        String sinParametros = url.contains("?") ? url.substring(0, url.indexOf('?')) : url;
        return sinParametros.substring(sinParametros.lastIndexOf('/') + 1);
    }

    public String getUsuario() {
        return usuario;
    }

    String getContrasena() {
        return contrasena;
    }
}
