package estructuras;

import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import modelo.Prestamo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Lista enlazada de préstamos")
class ListaPrestamosTest {

    static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    static Prestamo p(int numero, String carne, int diasAtras) {
        return new Prestamo(numero, carne, "LIT-112", HOY.minusDays(diasAtras));
    }

    @Nested
    @DisplayName("Lista vacía")
    class Vacia {
        ListaPrestamos lista = new ListaPrestamos();

        @Test
        @DisplayName("tamaño 0, está vacía y la cabeza es null")
        void estado() {
            assertEquals(0, lista.tamano());
            assertTrue(lista.estaVacia());
            assertNull(lista.getCabeza());
            assertEquals("null", lista.toString());
            assertEquals(0, lista.aArreglo().length);
        }

        @Test
        @DisplayName("eliminar lanza ElementoNoEncontradoException")
        void eliminar() {
            assertThrows(ElementoNoEncontradoException.class, () -> lista.eliminar(318));
        }

        @Test
        @DisplayName("buscar lanza excepción y contiene da false")
        void buscar() {
            assertThrows(ElementoNoEncontradoException.class, () -> lista.buscar(318));
            assertFalse(lista.contiene(318));
        }

        @Test
        @DisplayName("las consultas devuelven listas vacías")
        void consultas() {
            assertTrue(lista.buscarPorLector("L-0045").estaVacia());
            assertEquals(0, lista.contarPorLector("L-0045"));
            assertTrue(lista.obtenerAtrasados(HOY).estaVacia());
        }

        @Test
        @DisplayName("insertar el primero lo deja como cabeza")
        void insertarPrimero() {
            Prestamo nuevo = p(318, "L-0045", 0);
            lista.insertarFinal(nuevo);
            assertSame(nuevo, lista.getCabeza().getDato());
            assertNull(lista.getCabeza().getSiguiente());
            assertEquals(1, lista.tamano());
        }
    }

    @Nested
    @DisplayName("Un solo elemento")
    class UnSoloElemento {
        ListaPrestamos lista;

        @BeforeEach
        void preparar() {
            lista = new ListaPrestamos();
            lista.insertarFinal(p(318, "L-0045", 0));
        }

        @Test
        @DisplayName("tamaño 1, no está vacía y se muestra [318 | L-0045] -> null")
        void estado() {
            assertEquals(1, lista.tamano());
            assertFalse(lista.estaVacia());
            assertEquals("[318 | L-0045] -> null", lista.toString());
        }

        @Test
        @DisplayName("eliminar el único nodo deja la lista vacía")
        void eliminarUnico() {
            assertEquals(318, lista.eliminar(318).getNumero());
            assertTrue(lista.estaVacia());
            assertEquals(0, lista.tamano());
            assertNull(lista.getCabeza());
        }

        @Test
        @DisplayName("eliminar un número que no está no cambia la lista")
        void eliminarOtro() {
            assertThrows(ElementoNoEncontradoException.class, () -> lista.eliminar(999));
            assertEquals(1, lista.tamano());
        }

        @Test
        @DisplayName("buscar y contiene lo encuentran")
        void buscar() {
            assertEquals("L-0045", lista.buscar(318).getCarneBib());
            assertTrue(lista.contiene(318));
        }

        @Test
        @DisplayName("insertar otro lo agrega detrás")
        void insertarSegundo() {
            lista.insertarFinal(p(319, "L-0012", 0));
            assertEquals("[318 | L-0045] -> [319 | L-0012] -> null", lista.toString());
        }

        @Test
        @DisplayName("vaciar deja la lista vacía")
        void vaciar() {
            lista.vaciar();
            assertTrue(lista.estaVacia());
            assertEquals(0, lista.tamano());
        }
    }

    @Nested
    @DisplayName("Varios elementos")
    class VariosElementos {
        ListaPrestamos lista;

        @BeforeEach
        void preparar() {
            lista = new ListaPrestamos();
            lista.insertarFinal(p(311, "L-0072", 50));
            lista.insertarFinal(p(312, "L-0031", 25));
            lista.insertarFinal(p(313, "L-0012", 8));
            lista.insertarFinal(p(314, "L-0045", 5));
            lista.insertarFinal(p(316, "L-0012", 2));
        }

        @Test
        @DisplayName("insertarFinal conserva el orden de llegada y el 318 queda al final")
        void insertarAlFinal() {
            lista.insertarFinal(p(318, "L-0045", 0));
            assertEquals(6, lista.tamano());
            Prestamo[] arreglo = lista.aArreglo();
            assertEquals(318, arreglo[arreglo.length - 1].getNumero());
            assertEquals(311, lista.getCabeza().getDato().getNumero());
        }

        @Test
        @DisplayName("eliminar la cabeza")
        void eliminarCabeza() {
            lista.eliminar(311);
            assertEquals(312, lista.getCabeza().getDato().getNumero());
            assertEquals(4, lista.tamano());
        }

        @Test
        @DisplayName("eliminar del medio")
        void eliminarMedio() {
            lista.eliminar(313);
            assertEquals("[311 | L-0072] -> [312 | L-0031] -> [314 | L-0045] -> [316 | L-0012] -> null", lista.toString());
        }

        @Test
        @DisplayName("eliminar el último")
        void eliminarFinal() {
            lista.eliminar(316);
            assertEquals("[311 | L-0072] -> [312 | L-0031] -> [313 | L-0012] -> [314 | L-0045] -> null", lista.toString());
            lista.insertarFinal(p(318, "L-0045", 0));
            assertEquals(318, lista.aArreglo()[4].getNumero());
        }

        @Test
        @DisplayName("buscarPorLector devuelve sus préstamos en orden")
        void buscarPorLector() {
            ListaPrestamos deL0012 = lista.buscarPorLector("l-0012");
            assertEquals("[313 | L-0012] -> [316 | L-0012] -> null", deL0012.toString());
            assertEquals(2, lista.contarPorLector("L-0012"));
            assertEquals(5, lista.tamano());
        }

        @Test
        @DisplayName("obtenerAtrasados recorre la lista y compara con la fecha indicada")
        void atrasados() {
            assertEquals("[311 | L-0072] -> [312 | L-0031] -> null", lista.obtenerAtrasados(HOY).toString());
            assertEquals(0, lista.obtenerAtrasados(HOY.minusDays(40)).tamano());
            assertEquals(5, lista.obtenerAtrasados(HOY.plusDays(30)).tamano());
        }

        @Test
        @DisplayName("aArreglo copia los préstamos en el orden de la lista")
        void arreglo() {
            Prestamo[] a = lista.aArreglo();
            assertEquals(5, a.length);
            assertEquals(311, a[0].getNumero());
            assertEquals(316, a[4].getNumero());
        }
    }

    @Nested
    @DisplayName("Datos inválidos")
    class DatosInvalidos {
        ListaPrestamos lista = new ListaPrestamos();

        @Test
        @DisplayName("no se inserta un préstamo nulo")
        void nulo() {
            assertThrows(DatoInvalidoException.class, () -> lista.insertarFinal(null));
            assertTrue(lista.estaVacia());
        }

        @Test
        @DisplayName("no se repite un número de préstamo")
        void repetido() {
            lista.insertarFinal(p(318, "L-0045", 0));
            assertThrows(DatoInvalidoException.class, () -> lista.insertarFinal(p(318, "L-0012", 0)));
            assertEquals(1, lista.tamano());
        }

        @Test
        @DisplayName("un carné mal escrito en la búsqueda se rechaza")
        void carneInvalido() {
            assertThrows(DatoInvalidoException.class, () -> lista.buscarPorLector("45"));
        }

        @Test
        @DisplayName("la fecha de los atrasados es obligatoria")
        void fechaNula() {
            assertThrows(DatoInvalidoException.class, () -> lista.obtenerAtrasados(null));
        }

        @Test
        @DisplayName("eliminar un número no positivo se rechaza")
        void numeroNoPositivo() {
            assertThrows(DatoInvalidoException.class, () -> lista.eliminar(-5));
        }
    }
}
