package servicio;

import estructuras.ListaPrestamos;
import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import modelo.Categoria;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Libro;
import modelo.Prestamo;
import modelo.Rol;
import modelo.Usuario;
import modelo.Validar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Casos de prueba funcionales del CU-00 Iniciar sesión")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaIniciarSesionTest {
    DatosEnMemoria datos;
    BibliotecaServicio servicio;

    @BeforeEach
    void preparar() {
        datos = DatosEnMemoria.ejemploDelEnunciado();
        servicio = datos.servicio();
    }

    static void mensaje(Class<? extends RuntimeException> tipo, String esperado, Executable accion) {
        RuntimeException e = assertThrows(tipo, accion);
        assertTrue(e.getMessage().contains(esperado), "Mensaje recibido: " + e.getMessage());
    }

    static String numeros(ListaPrestamos lista) {
        Prestamo[] arreglo = lista.aArreglo();
        int[] r = new int[arreglo.length];
        for (int i = 0; i < arreglo.length; i++) {
            r[i] = arreglo[i].getNumero();
        }
        return Arrays.toString(r);
    }

    AutenticacionServicio auth;
    Usuario bibliotecaria;
    Usuario directora;

    @BeforeEach
    void usuarios() {
        String salB = Seguridad.generarSal();
        String salD = Seguridad.generarSal();
        bibliotecaria = new Usuario(1, "bibliotecaria", Seguridad.resumen(salB, "biblio2026"), salB,
                Rol.BIBLIOTECARIA, "Marta González Díaz");
        directora = new Usuario(2, "directora", Seguridad.resumen(salD, "directora2026"), salD,
                Rol.DIRECTORA, "Rosa Hernández Martínez");
        auth = new AutenticacionServicio(nombre -> "bibliotecaria".equals(nombre) ? Optional.of(bibliotecaria)
                : "directora".equals(nombre) ? Optional.of(directora) : Optional.empty());
    }

    @Test
    @DisplayName("CP00.1 Inicio de sesión correcto de la bibliotecaria")
    void cp1Bibliotecaria() {
        Usuario u = auth.iniciarSesion("bibliotecaria", "biblio2026");
        assertEquals(Rol.BIBLIOTECARIA, u.getRol());
        assertSame(u, auth.getUsuarioActual());
    }

    @Test
    @DisplayName("CP00.2 Inicio de sesión correcto de la directora")
    void cp2Directora() {
        assertEquals(Rol.DIRECTORA, auth.iniciarSesion("directora", "directora2026").getRol());
    }

    @Test
    @DisplayName("CP00.3 Usuario o contraseña vacíos")
    void cp3Vacios() {
        mensaje(DatoInvalidoException.class, "Escriba el usuario y la contraseña.", () -> auth.iniciarSesion("", ""));
        mensaje(DatoInvalidoException.class, "Escriba el usuario y la contraseña.",
                () -> auth.iniciarSesion("bibliotecaria", ""));
        assertNull(auth.getUsuarioActual());
    }

    @Test
    @DisplayName("CP00.4 Contraseña incorrecta")
    void cp4ContrasenaIncorrecta() {
        mensaje(DatoInvalidoException.class, "Usuario o contraseña incorrectos.",
                () -> auth.iniciarSesion("bibliotecaria", "Biblio2026"));
        assertNull(auth.getUsuarioActual());
    }

    @Test
    @DisplayName("CP00.5 Usuario que no existe")
    void cp5UsuarioInexistente() {
        mensaje(DatoInvalidoException.class, "Usuario o contraseña incorrectos.",
                () -> auth.iniciarSesion("juan", "biblio2026"));
    }

    @Test
    @DisplayName("CP00.6 Cerrar sesión")
    void cp6CerrarSesion() {
        auth.iniciarSesion("bibliotecaria", "biblio2026");
        auth.cerrarSesion();
        assertNull(auth.getUsuarioActual());
    }
}
