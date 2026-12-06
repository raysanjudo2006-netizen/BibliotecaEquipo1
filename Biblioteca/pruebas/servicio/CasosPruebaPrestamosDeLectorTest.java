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

@DisplayName("Casos de prueba funcionales del CU-03 Gestionar préstamos: sección Localizar préstamos de un lector")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaPrestamosDeLectorTest {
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
    @DisplayName("CP03.15 Lector con préstamos activos")
    void cp1ConPrestamos() {
        assertEquals("[313, 316, 317]", numeros(servicio.prestamosDeLector("L-0012")));
    }

    @Test
    @DisplayName("CP03.16 Lector sin préstamos activos")
    void cp2SinPrestamos() {
        assertTrue(servicio.prestamosDeLector("L-0058").estaVacia());
    }

    @Test
    @DisplayName("CP03.17 Carné con formato incorrecto")
    void cp3CarneInvalido() {
        mensaje(DatoInvalidoException.class, "El carné de la biblioteca «12» no es válido",
                () -> servicio.prestamosDeLector("12"));
    }

    @Test
    @DisplayName("CP03.18 Lector que no existe")
    void cp4Inexistente() {
        mensaje(ElementoNoEncontradoException.class, "No existe ningún lector con el carné L-9999.",
                () -> servicio.prestamosDeLector("L-9999"));
    }
}
