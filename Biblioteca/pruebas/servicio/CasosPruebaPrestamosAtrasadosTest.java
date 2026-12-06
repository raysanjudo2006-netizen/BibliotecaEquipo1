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

@DisplayName("Casos de prueba funcionales del CU-03 Gestionar préstamos: sección Listar préstamos atrasados")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaPrestamosAtrasadosTest {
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
    @DisplayName("CP03.19 Atrasados a la fecha de hoy")
    void cp1Hoy() {
        assertEquals("[311, 312]", numeros(servicio.prestamosAtrasados(DatosEnMemoria.HOY)));
    }

    @Test
    @DisplayName("CP03.20 Atrasados a una fecha futura")
    void cp2Futura() {
        assertEquals("[311, 312, 313]", numeros(servicio.prestamosAtrasados(DatosEnMemoria.HOY.plusDays(10))));
    }

    @Test
    @DisplayName("CP03.21 Atrasados a una fecha pasada")
    void cp3Pasada() {
        assertEquals("[311]", numeros(servicio.prestamosAtrasados(DatosEnMemoria.HOY.minusDays(20))));
    }

    @Test
    @DisplayName("CP03.22 Ningún préstamo atrasado a esa fecha")
    void cp4Ninguno() {
        assertTrue(servicio.prestamosAtrasados(DatosEnMemoria.HOY.minusDays(40)).estaVacia());
    }

    @Test
    @DisplayName("CP03.23 Fecha vacía")
    void cp5FechaVacia() {
        mensaje(DatoInvalidoException.class, "Falta indicar la fecha.", () -> servicio.prestamosAtrasados(null));
    }
}
