package estructuras;

import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import modelo.Prestamo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Caja blanca de ListaPrestamos.eliminar(): V(G) = 6, un caso por camino básico")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class EliminarCajaBlancaTest {

    static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    static ListaPrestamos lista(int... numeros) {
        ListaPrestamos l = new ListaPrestamos();
        for (int n : numeros) {
            l.insertarFinal(new Prestamo(n, "L-0045", "LIT-112", HOY));
        }
        return l;
    }

    @Test
    @DisplayName("Camino 1: número <= 0 → DatoInvalidoException")
    void camino1() {
        ListaPrestamos l = lista(311);
        assertThrows(DatoInvalidoException.class, () -> l.eliminar(0));
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 2: lista vacía → ElementoNoEncontradoException")
    void camino2() {
        ListaPrestamos l = lista();
        assertThrows(ElementoNoEncontradoException.class, () -> l.eliminar(318));
    }

    @Test
    @DisplayName("Camino 3: el número está en la cabeza → se elimina la cabeza")
    void camino3() {
        ListaPrestamos l = lista(318, 319);
        Prestamo eliminado = l.eliminar(318);
        assertEquals(318, eliminado.getNumero());
        assertEquals(319, l.getCabeza().getDato().getNumero());
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 4: un solo nodo que no coincide, el ciclo no se ejecuta → ElementoNoEncontradoException")
    void camino4() {
        ListaPrestamos l = lista(311);
        assertThrows(ElementoNoEncontradoException.class, () -> l.eliminar(318));
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 5: coincide en la primera vuelta del ciclo → se elimina el segundo nodo")
    void camino5() {
        ListaPrestamos l = lista(311, 318);
        assertEquals(318, l.eliminar(318).getNumero());
        assertEquals("[311 | L-0045] -> null", l.toString());
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 6: el ciclo recorre sin coincidir y termina → ElementoNoEncontradoException")
    void camino6() {
        ListaPrestamos l = lista(311, 312, 313);
        assertThrows(ElementoNoEncontradoException.class, () -> l.eliminar(318));
        assertEquals(3, l.tamano());
        assertTrue(l.contiene(313));
    }
}
