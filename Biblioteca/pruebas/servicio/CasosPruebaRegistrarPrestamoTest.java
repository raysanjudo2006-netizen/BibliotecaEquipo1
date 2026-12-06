package servicio;

import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import modelo.Prestamo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Casos de prueba funcionales del CU-03 Gestionar préstamos: sección Registrar préstamo")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaRegistrarPrestamoTest {

    DatosEnMemoria datos;
    BibliotecaServicio servicio;

    @BeforeEach
    void preparar() {
        datos = DatosEnMemoria.ejemploDelEnunciado();
        servicio = datos.servicio();
    }

    private void rechazado(Class<? extends RuntimeException> tipo, String textoEsperado, Executable accion) {
        long antes = datos.prestamos.size();
        RuntimeException e = assertThrows(tipo, accion);
        assertTrue(e.getMessage().contains(textoEsperado), "Mensaje recibido: " + e.getMessage());
        assertEquals(antes, datos.prestamos.size());
        assertEquals(7, servicio.totalPrestamosActivos());
    }

    @Test
    @DisplayName("CP03.01 Escenario válido: L-0045 + LIT-112 → préstamo 318 al final de la lista")
    void cp1Valido() {
        Prestamo p = servicio.registrarPrestamo("L-0045", "LIT-112");
        assertEquals(318, p.getNumero());
        assertEquals(318, servicio.getLista().aArreglo()[7].getNumero());
        assertEquals(1, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("CP03.02 Formato inválido: carné «45» → aviso de formato, no se guarda nada")
    void cp2FormatoInvalido() {
        rechazado(DatoInvalidoException.class, "L-0045", () -> servicio.registrarPrestamo("45", "LIT-112"));
        rechazado(DatoInvalidoException.class, "LIT-112", () -> servicio.registrarPrestamo("L-0045", "LIT112"));
    }

    @Test
    @DisplayName("CP03.03 Lector inexistente: L-9999 → «No existe ningún lector»")
    void cp3LectorInexistente() {
        rechazado(ElementoNoEncontradoException.class, "No existe ningún lector",
                () -> servicio.registrarPrestamo("L-9999", "LIT-112"));
    }

    @Test
    @DisplayName("CP03.04 Lector suspendido: L-0072 → «está suspendido»")
    void cp4LectorSuspendido() {
        rechazado(ReglaNegocioException.class, "suspendido", () -> servicio.registrarPrestamo("L-0072", "LIT-112"));
    }

    @Test
    @DisplayName("CP03.05 Tope de 3 préstamos: L-0012 → «ya tiene 3 préstamos activos»")
    void cp5Tope() {
        rechazado(ReglaNegocioException.class, "3 préstamos activos",
                () -> servicio.registrarPrestamo("L-0012", "LIT-205"));
    }

    @Test
    @DisplayName("CP03.06 Libro inexistente: LIT-999 → «No existe ningún libro»")
    void cp6LibroInexistente() {
        rechazado(ElementoNoEncontradoException.class, "No existe ningún libro",
                () -> servicio.registrarPrestamo("L-0045", "LIT-999"));
    }

    @Test
    @DisplayName("CP03.07 Libro de consulta: CON-001 → «es de consulta»")
    void cp7Consulta() {
        rechazado(ReglaNegocioException.class, "es de consulta",
                () -> servicio.registrarPrestamo("L-0045", "CON-001"));
    }

    @Test
    @DisplayName("CP03.08 Sin ejemplares: INF-024 → «No quedan ejemplares disponibles»")
    void cp8SinEjemplares() {
        rechazado(ReglaNegocioException.class, "No quedan ejemplares disponibles",
                () -> servicio.registrarPrestamo("L-0045", "INF-024"));
    }
}
