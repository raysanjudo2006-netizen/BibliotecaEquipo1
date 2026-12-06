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

@DisplayName("Caja blanca de ListaPrestamos.insertarFinal(): V(G) = 5, un caso por camino básico")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class InsertarFinalCajaBlancaTest {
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
    @DisplayName("Camino 1: el préstamo es nulo")
    void camino1() {
        ListaPrestamos l = new ListaPrestamos();
        DatoInvalidoException e = assertThrows(DatoInvalidoException.class, () -> l.insertarFinal(null));
        assertEquals("No se puede insertar un préstamo vacío (nulo) en la lista.", e.getMessage());
        assertEquals(0, l.tamano());
    }

    @Test
    @DisplayName("Camino 2: la lista está vacía y el préstamo pasa a ser la cabeza")
    void camino2() {
        ListaPrestamos l = new ListaPrestamos();
        l.insertarFinal(prestamo(318, "L-0045", 0));
        assertEquals("[318 | L-0045] -> null", l.toString());
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 3: el número ya está en la cabeza")
    void camino3() {
        ListaPrestamos l = lista(prestamo(318, "L-0045", 0));
        DatoInvalidoException e = assertThrows(DatoInvalidoException.class,
                () -> l.insertarFinal(prestamo(318, "L-0012", 0)));
        assertEquals("El préstamo número 318 ya está en la lista de préstamos activos.", e.getMessage());
        assertEquals(1, l.tamano());
    }

    @Test
    @DisplayName("Camino 4: un solo nodo distinto, se enlaza detrás de la cabeza")
    void camino4() {
        ListaPrestamos l = lista(prestamo(311, "L-0072", 0));
        l.insertarFinal(prestamo(318, "L-0045", 0));
        assertEquals("[311 | L-0072] -> [318 | L-0045] -> null", l.toString());
        assertEquals(2, l.tamano());
    }

    @Test
    @DisplayName("Camino 5: el ciclo avanza al menos una vez y se enlaza al final")
    void camino5() {
        ListaPrestamos l = lista(prestamo(311, "L-0072", 0), prestamo(312, "L-0031", 0));
        l.insertarFinal(prestamo(318, "L-0045", 0));
        assertEquals("[311 | L-0072] -> [312 | L-0031] -> [318 | L-0045] -> null", l.toString());
        assertEquals(3, l.tamano());
    }
}
