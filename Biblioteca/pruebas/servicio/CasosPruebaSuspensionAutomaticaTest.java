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

@DisplayName("Casos de prueba funcionales del regla RN-07 Suspensión automática (CU-00 y CU-03)")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaSuspensionAutomaticaTest {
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

    BibliotecaServicio servicioDia(int diasDespues) {
        Clock reloj = Clock.fixed(DatosEnMemoria.HOY.plusDays(diasDespues).atStartOfDay(DatosEnMemoria.ZONA).toInstant(),
                DatosEnMemoria.ZONA);
        return new BibliotecaServicio(datos.libroDAO, datos.lectorDAO, datos.prestamoDAO, reloj);
    }

    @Test
    @DisplayName("CP03.27 Al iniciar se suspende al lector con más de 30 días de atraso")
    void cp1SuspendeAlIniciar() {
        assertEquals(1, servicioDia(21).iniciar());
        assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0031").getEstado());
    }

    @Test
    @DisplayName("CP03.28 Con 30 días justos de atraso no se suspende")
    void cp2TreintaDias() {
        assertEquals(0, servicioDia(20).iniciar());
        assertEquals(EstadoLector.ACTIVO, datos.lectores.get("L-0031").getEstado());
    }

    @Test
    @DisplayName("CP03.29 Se suspende al pedir un préstamo con más de 30 días de atraso")
    void cp3AlPedirPrestamo() {
        datos.lectores.get("L-0072").setEstado(EstadoLector.ACTIVO);
        mensaje(ReglaNegocioException.class, "tiene el préstamo 311 con 35 días de atraso: queda suspendido",
                () -> servicio.registrarPrestamo("L-0072", "LIT-205"));
        assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0072").getEstado());
        assertEquals(7, servicio.totalPrestamosActivos());
    }

    @Test
    @DisplayName("CP03.30 Un lector ya suspendido no se vuelve a contar")
    void cp4YaSuspendido() {
        assertEquals(0, servicioDia(0).iniciar());
    }
}
