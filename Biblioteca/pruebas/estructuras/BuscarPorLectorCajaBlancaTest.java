package estructuras;

import excepciones.DatoInvalidoException;
import modelo.Prestamo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Caja blanca de ListaPrestamos.buscarPorLector(): V(G) = 3, un caso por camino básico")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class BuscarPorLectorCajaBlancaTest {
    static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    static Prestamo prestamo(int numero, String carne, int diasAtras) {
        return new Prestamo(numero, carne, "LIT-112", HOY.minusDays(diasAtras));
    }

    static ListaPrestamos lista(Prestamo... prestamos) {
        ListaPrestamos l = new ListaPrestamos();
        for (Prestamo p : prestamos) {
            l.insertarFinal(p);
        }
        return l;
    }

    @Test
    @DisplayName("Camino 1: la lista está vacía, el ciclo no se ejecuta")
    void camino1() {
        assertTrue(new ListaPrestamos().buscarPorLector("L-0045").estaVacia());
    }

    @Test
    @DisplayName("Camino 2: el préstamo es del lector y se agrega al resultado")
    void camino2() {
        ListaPrestamos l = lista(prestamo(314, "L-0045", 5));
        ListaPrestamos r = l.buscarPorLector("L-0045");
        assertEquals("[314 | L-0045] -> null", r.toString());
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 3: el préstamo es de otro lector y no se agrega")
    void camino3() {
        ListaPrestamos l = lista(prestamo(313, "L-0012", 8));
        assertTrue(l.buscarPorLector("L-0045").estaVacia());
    }
}
