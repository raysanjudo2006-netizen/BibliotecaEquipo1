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

@DisplayName("Caja blanca de BibliotecaServicio.registrarPrestamo(): V(G) = 9, un caso por camino básico")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class RegistrarPrestamoCajaBlancaTest {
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

    @Test
    @DisplayName("Camino 1: el lector no existe")
    void camino1() {
        mensaje(ElementoNoEncontradoException.class, "No existe ningún lector con el carné L-9999.",
                () -> servicio.registrarPrestamo("L-9999", "LIT-112"));
    }

    @Test
    @DisplayName("Camino 2: el lector está suspendido")
    void camino2() {
        mensaje(ReglaNegocioException.class, "está suspendido y no puede recibir préstamos.",
                () -> servicio.registrarPrestamo("L-0072", "LIT-112"));
    }

    @Test
    @DisplayName("Camino 3: el lector activo tiene un préstamo con más de 30 días de atraso")
    void camino3() {
        datos.lectores.get("L-0072").setEstado(EstadoLector.ACTIVO);
        mensaje(ReglaNegocioException.class, "queda suspendido y no puede recibir préstamos.",
                () -> servicio.registrarPrestamo("L-0072", "LIT-112"));
    }

    @Test
    @DisplayName("Camino 4: el lector ya tiene 3 préstamos activos")
    void camino4() {
        mensaje(ReglaNegocioException.class, "ya tiene 3 préstamos activos; nadie puede tener más de 3.",
                () -> servicio.registrarPrestamo("L-0012", "LIT-205"));
    }

    @Test
    @DisplayName("Camino 5: el libro no existe")
    void camino5() {
        mensaje(ElementoNoEncontradoException.class, "No existe ningún libro con el código LIT-999.",
                () -> servicio.registrarPrestamo("L-0045", "LIT-999"));
    }

    @Test
    @DisplayName("Camino 6: el libro está dado de baja")
    void camino6() {
        servicio.darDeBajaLibro("LIT-205");
        mensaje(ReglaNegocioException.class, "está dado de baja y no se puede prestar.",
                () -> servicio.registrarPrestamo("L-0045", "LIT-205"));
    }

    @Test
    @DisplayName("Camino 7: el libro es de consulta")
    void camino7() {
        mensaje(ReglaNegocioException.class, "es de consulta: los diccionarios y enciclopedias no salen a domicilio.",
                () -> servicio.registrarPrestamo("L-0045", "CON-001"));
    }

    @Test
    @DisplayName("Camino 8: no quedan ejemplares disponibles")
    void camino8() {
        mensaje(ReglaNegocioException.class, "No quedan ejemplares disponibles de «Cuentos de Guane» (INF-024)",
                () -> servicio.registrarPrestamo("L-0045", "INF-024"));
    }

    @Test
    @DisplayName("Camino 9: se registra el préstamo 318 al final de la lista")
    void camino9() {
        Prestamo p = servicio.registrarPrestamo("L-0045", "LIT-112");
        assertEquals(318, p.getNumero());
        assertEquals(DatosEnMemoria.HOY.plusDays(15), p.getFechaPrevistaDevolucion());
        assertEquals(318, servicio.getLista().aArreglo()[7].getNumero());
        assertEquals(1, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
    }
}
