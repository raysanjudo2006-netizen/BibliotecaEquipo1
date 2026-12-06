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

@DisplayName("Casos de prueba funcionales del CU-03 Gestionar préstamos: sección Registrar devolución")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaRegistrarDevolucionTest {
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
    @DisplayName("CP03.09 Devolución correcta del préstamo 318")
    void cp1Correcta() {
        servicio.registrarPrestamo("L-0045", "LIT-112");
        assertEquals(1, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
        Prestamo devuelto = servicio.registrarDevolucion(318);
        assertTrue(devuelto.estaDevuelto());
        assertFalse(servicio.getLista().contiene(318));
        assertEquals(7, servicio.totalPrestamosActivos());
        assertEquals(2, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("CP03.10 Número de préstamo que no es un número")
    void cp2NoNumerico() {
        mensaje(DatoInvalidoException.class, "debe ser un número entero (se escribió «abc»)",
                () -> Validar.entero("abc", "el número de préstamo"));
    }

    @Test
    @DisplayName("CP03.11 Número de préstamo cero o negativo")
    void cp3NoPositivo() {
        mensaje(ElementoNoEncontradoException.class, "No hay ningún préstamo activo con el número 0.",
                () -> servicio.getLista().buscar(Validar.entero("0", "el número de préstamo")));
        mensaje(DatoInvalidoException.class, "El número de préstamo debe ser un entero positivo (por ejemplo, 318).",
                () -> servicio.registrarDevolucion(0));
    }

    @Test
    @DisplayName("CP03.12 Préstamo que no existe")
    void cp4Inexistente() {
        mensaje(ElementoNoEncontradoException.class, "No hay ningún préstamo activo con el número 999.",
                () -> servicio.registrarDevolucion(999));
        assertEquals(7, servicio.totalPrestamosActivos());
    }

    @Test
    @DisplayName("CP03.13 Préstamo que ya fue devuelto")
    void cp5YaDevuelto() {
        mensaje(ElementoNoEncontradoException.class, "No hay ningún préstamo activo con el número 301.",
                () -> servicio.registrarDevolucion(301));
    }

    @Test
    @DisplayName("CP03.14 Falla la base de datos al guardar la devolución")
    void cp6FallaLaBase() {
        datos.fallarAlDevolver = true;
        assertThrows(AccesoDatosException.class, () -> servicio.registrarDevolucion(314));
        assertTrue(servicio.getLista().contiene(314));
        assertEquals(7, servicio.totalPrestamosActivos());
    }
}
