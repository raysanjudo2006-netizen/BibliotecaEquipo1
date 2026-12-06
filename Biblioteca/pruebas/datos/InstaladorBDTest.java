package datos;

import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Configuración de la conexión e instalador de la base")
class InstaladorBDTest {

    private static Path escribir(Path archivo, String contrasena) throws Exception {
        Files.writeString(archivo, "db.contrasena=" + contrasena + "\n", StandardCharsets.UTF_8);
        return archivo;
    }

    @Nested
    @DisplayName("Orden de lectura de db.properties")
    class Orden {
        @TempDir
        Path carpeta;

        @Test
        @DisplayName("sin archivos ni variables se usa la configuración interna")
        void soloInterna() {
            Properties p = ConexionBD.leerConfiguracion(carpeta.resolve("no.properties"),
                    carpeta.resolve("tampoco.properties"), Map.of());
            assertEquals("jdbc:postgresql://127.0.0.1:5432/biblioteca_municipal", p.getProperty("db.url"));
            assertEquals("postgres", p.getProperty("db.usuario"));
            assertEquals("", p.getProperty("db.contrasena"));
        }

        @Test
        @DisplayName("el archivo de la carpeta del usuario reemplaza a la interna")
        void usuarioGanaAInterna() throws Exception {
            Path usuario = escribir(carpeta.resolve("usuario.properties"), "uno");
            Properties p = ConexionBD.leerConfiguracion(usuario, carpeta.resolve("no.properties"), Map.of());
            assertEquals("uno", p.getProperty("db.contrasena"));
            assertEquals("postgres", p.getProperty("db.usuario"));
        }

        @Test
        @DisplayName("config/db.properties reemplaza al archivo del usuario")
        void localGanaAUsuario() throws Exception {
            Path usuario = escribir(carpeta.resolve("usuario.properties"), "uno");
            Path local = escribir(carpeta.resolve("local.properties"), "dos");
            assertEquals("dos", ConexionBD.leerConfiguracion(usuario, local, Map.of()).getProperty("db.contrasena"));
        }

        @Test
        @DisplayName("las variables de entorno ganan a todos los archivos y las vacías no cuentan")
        void entornoGana() throws Exception {
            Path usuario = escribir(carpeta.resolve("usuario.properties"), "uno");
            Path local = escribir(carpeta.resolve("local.properties"), "dos");
            Properties p = ConexionBD.leerConfiguracion(usuario, local,
                    Map.of("BIBLIOTECA_DB_PASSWORD", "tres", "BIBLIOTECA_DB_USER", " "));
            assertEquals("tres", p.getProperty("db.contrasena"));
            assertEquals("postgres", p.getProperty("db.usuario"));
        }
    }

    @Nested
    @DisplayName("Scripts SQL dentro del programa")
    class Scripts {
        @Test
        @DisplayName("01_creacion.sql y 02_datos_prueba.sql están en el classpath y no tienen comandos de psql")
        void existenSinComandos() {
            String creacion = InstaladorBD.leerScript("01_creacion.sql");
            String datos = InstaladorBD.leerScript("02_datos_prueba.sql");
            assertTrue(creacion.contains("CREATE TABLE prestamo"));
            assertTrue(datos.contains("INSERT INTO prestamo"));
            for (String texto : new String[]{creacion, datos}) {
                for (String linea : texto.split("\\R")) {
                    assertFalse(linea.stripLeading().startsWith("\\"), linea);
                }
            }
        }

        @Test
        @DisplayName("un script con un comando de psql se rechaza indicando la línea")
        void rechazaComandoPsql() {
            AccesoDatosException e = assertThrows(AccesoDatosException.class,
                    () -> InstaladorBD.comprobarSinComandosPsql("x.sql", "SELECT 1;\n\\encoding UTF8\n"));
            assertTrue(e.getMessage().contains("línea 2"), e.getMessage());
        }

        @Test
        @DisplayName("un script que no existe da un mensaje claro")
        void scriptInexistente() {
            AccesoDatosException e = assertThrows(AccesoDatosException.class,
                    () -> InstaladorBD.leerScript("99_no_existe.sql"));
            assertTrue(e.getMessage().contains("No se encontró"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("Datos del asistente de conexión")
    class Datos {
        @Test
        @DisplayName("se validan servidor, puerto, nombre de la base y usuario")
        void validaciones() {
            assertThrows(DatoInvalidoException.class, () -> new InstaladorBD(" ", "5432", "b", "postgres", ""));
            assertThrows(DatoInvalidoException.class, () -> new InstaladorBD("127.0.0.1", "abc", "b", "postgres", ""));
            assertThrows(DatoInvalidoException.class, () -> new InstaladorBD("127.0.0.1", "70000", "b", "postgres", ""));
            assertThrows(DatoInvalidoException.class,
                    () -> new InstaladorBD("127.0.0.1", "5432", "Biblioteca; DROP", "postgres", ""));
            assertThrows(DatoInvalidoException.class, () -> new InstaladorBD("127.0.0.1", "5432", "b", "", ""));
        }

        @Test
        @DisplayName("se toman servidor, puerto y base de la URL de la configuración")
        void desdeUrl() {
            InstaladorBD i = InstaladorBD.desde(new ConexionBD("jdbc:postgresql://servidor:5433/otra_base", "ana", "x"));
            assertEquals("servidor", i.getServidor());
            assertEquals(5433, i.getPuerto());
            assertEquals("otra_base", i.getBase());
            assertEquals("ana", i.getUsuario());
            assertEquals("jdbc:postgresql://servidor:5433/otra_base", i.url());
        }

        @Test
        @DisplayName("guardar escribe un db.properties sin comentarios que se vuelve a leer igual")
        void guardarYLeer(@TempDir Path carpeta) throws Exception {
            InstaladorBD i = new InstaladorBD("127.0.0.1", "5432", "biblioteca_prueba", "postgres", "a b=c\\dñ");
            Path archivo = i.guardar(carpeta.resolve("nueva").resolve("db.properties"));
            String texto = Files.readString(archivo, StandardCharsets.UTF_8);
            assertFalse(texto.contains("#"), texto);
            Properties p = ConexionBD.leerConfiguracion(archivo, null, Map.of());
            assertEquals("jdbc:postgresql://127.0.0.1:5432/biblioteca_prueba", p.getProperty("db.url"));
            assertEquals("a b=c\\dñ", p.getProperty("db.contrasena"));
        }
    }
}
