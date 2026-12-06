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

@DisplayName("Caja blanca de ListaPrestamos.obtenerAtrasados(): V(G) = 3, un caso por camino básico")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class ObtenerAtrasadosCajaBlancaTest {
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
        assertTrue(new ListaPrestamos().obtenerAtrasados(HOY).estaVacia());
    }

    @Test
    @DisplayName("Camino 2: el préstamo está atrasado y se agrega al resultado")
    void camino2() {
        ListaPrestamos l = lista(prestamo(312, "L-0031", 25));
        assertEquals("[312 | L-0031] -> null", l.obtenerAtrasados(HOY).toString());
    }

    @Test
    @DisplayName("Camino 3: el préstamo está al día y no se agrega")
    void camino3() {
        ListaPrestamos l = lista(prestamo(314, "L-0045", 5));
        assertTrue(l.obtenerAtrasados(HOY).estaVacia());
    }
}
