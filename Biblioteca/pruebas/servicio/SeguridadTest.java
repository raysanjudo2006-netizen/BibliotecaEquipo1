package servicio;

import excepciones.DatoInvalidoException;
import modelo.Rol;
import modelo.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Seguridad: contraseñas con SHA-256 y sal")
class SeguridadTest {

    static final String SAL = "17d5c1771abc1cdce055cfda70dc6418";
    static final String HASH = "eb57b5c2d4c0cb83db5ec22a997d514fe0ce112717c0948267a07a06681fe29b";

    @Test
    @DisplayName("el resumen de biblio2026 coincide con el del script de datos de prueba")
    void coincideConElScript() throws Exception {
        String script = Files.readString(Path.of("basedatos", "02_datos_prueba.sql"), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("\\('bibliotecaria',\\s*'([0-9a-f]{64})',\\s*'([0-9a-f]+)'").matcher(script);
        assertTrue(m.find(), "No se encontró el usuario bibliotecaria en el script");
        assertEquals(m.group(1), Seguridad.resumen(m.group(2), "biblio2026"));
        assertEquals(HASH, Seguridad.resumen(SAL, "biblio2026"));
    }

    @Test
    @DisplayName("verificar acepta la contraseña correcta y rechaza las demás")
    void verificar() {
        assertTrue(Seguridad.verificar("biblio2026", SAL, HASH));
        assertFalse(Seguridad.verificar("Biblio2026", SAL, HASH));
        assertFalse(Seguridad.verificar("", SAL, HASH));
        assertFalse(Seguridad.verificar(null, SAL, HASH));
    }

    @Test
    @DisplayName("la sal es aleatoria: la misma contraseña da resúmenes distintos")
    void salAleatoria() {
        String s1 = Seguridad.generarSal();
        String s2 = Seguridad.generarSal();
        assertEquals(32, s1.length());
        assertNotEquals(s1, s2);
        assertNotEquals(Seguridad.resumen(s1, "clave"), Seguridad.resumen(s2, "clave"));
        assertEquals(64, Seguridad.resumen(s1, "clave").length());
    }

    @Test
    @DisplayName("iniciar sesión: correcto, contraseña mala y usuario inexistente dan el mismo mensaje")
    void inicioDeSesion() {
        Usuario bibliotecaria = new Usuario(1, "bibliotecaria", HASH, SAL, Rol.BIBLIOTECARIA, "Marta González Díaz");
        AutenticacionServicio auth = new AutenticacionServicio(
                nombre -> "bibliotecaria".equals(nombre) ? Optional.of(bibliotecaria) : Optional.empty());

        assertSame(bibliotecaria, auth.iniciarSesion("bibliotecaria", "biblio2026"));
        assertSame(bibliotecaria, auth.getUsuarioActual());

        DatoInvalidoException mala = assertThrows(DatoInvalidoException.class,
                () -> auth.iniciarSesion("bibliotecaria", "otra"));
        DatoInvalidoException inexistente = assertThrows(DatoInvalidoException.class,
                () -> auth.iniciarSesion("nadie", "otra"));
        assertEquals(AutenticacionServicio.MENSAJE_INCORRECTO, mala.getMessage());
        assertEquals(mala.getMessage(), inexistente.getMessage());
        assertThrows(DatoInvalidoException.class, () -> auth.iniciarSesion("", ""));

        auth.cerrarSesion();
        assertEquals(null, auth.getUsuarioActual());
    }
}
