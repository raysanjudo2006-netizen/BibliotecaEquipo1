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

@DisplayName("Casos de prueba funcionales del CU-03 Gestionar préstamos: sección Consultar total de préstamos activos")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaTotalActivosTest {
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
    @DisplayName("CP03.24 Total con los datos de ejemplo")
    void cp1Total() {
        assertEquals(7, servicio.totalPrestamosActivos());
        assertFalse(servicio.getLista().estaVacia());
    }

    @Test
    @DisplayName("CP03.25 El total cambia al registrar y al devolver")
    void cp2Cambia() {
        servicio.registrarPrestamo("L-0045", "LIT-112");
        assertEquals(8, servicio.totalPrestamosActivos());
        servicio.registrarDevolucion(318);
        assertEquals(7, servicio.totalPrestamosActivos());
    }

    @Test
    @DisplayName("CP03.26 Lista vacía")
    void cp3Vacia() {
        BibliotecaServicio vacio = new DatosEnMemoria().servicio();
        assertEquals(0, vacio.totalPrestamosActivos());
        assertTrue(vacio.getLista().estaVacia());
    }
}
