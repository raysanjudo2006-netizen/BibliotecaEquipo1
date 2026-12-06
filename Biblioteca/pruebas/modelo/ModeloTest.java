package modelo;

import excepciones.DatoInvalidoException;
import excepciones.ReglaNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Modelo: préstamo, libro, lector y validaciones")
class ModeloTest {

    static final LocalDate HOY = LocalDate.of(2026, 11, 18);

    @Nested
    @DisplayName("Préstamo")
    class PrestamoTest {

        @Test
        @DisplayName("la fecha prevista es la del préstamo más 15 días")
        void fechaPrevista() {
            Prestamo p = new Prestamo(318, "L-0045", "LIT-112", HOY);
            assertEquals(LocalDate.of(2026, 12, 3), p.getFechaPrevistaDevolucion());
        }

        @Test
        @DisplayName("el día de la fecha prevista sigue activo; al día siguiente está atrasado")
        void limiteDelPlazo() {
            Prestamo p = new Prestamo(318, "L-0045", "LIT-112", HOY.minusDays(15));
            assertEquals(EstadoPrestamo.ACTIVO, p.getEstado(HOY));
            assertFalse(p.estaAtrasado(HOY));
            assertEquals(EstadoPrestamo.ATRASADO, p.getEstado(HOY.plusDays(1)));
            assertEquals(1, p.diasAtraso(HOY.plusDays(1)));
        }

        @Test
        @DisplayName("30 días de atraso no suspenden; 31 sí")
        void reglaDeLos30Dias() {
            Prestamo p = new Prestamo(311, "L-0072", "INF-008", HOY.minusDays(45));
            assertEquals(30, p.diasAtraso(HOY));
            assertFalse(p.provocaSuspension(HOY));
            assertTrue(p.provocaSuspension(HOY.plusDays(1)));
        }

        @Test
        @DisplayName("al devolverse pasa a devuelto y ya no está atrasado")
        void devolucion() {
            Prestamo p = new Prestamo(311, "L-0072", "INF-008", HOY.minusDays(50));
            p.registrarDevolucion(HOY);
            assertEquals(EstadoPrestamo.DEVUELTO, p.getEstado(HOY));
            assertEquals(0, p.diasAtraso(HOY));
            assertFalse(p.provocaSuspension(HOY));
        }

        @Test
        @DisplayName("la devolución no puede ser anterior al préstamo ni repetirse")
        void devolucionInvalida() {
            Prestamo p = new Prestamo(318, "L-0045", "LIT-112", HOY);
            assertThrows(DatoInvalidoException.class, () -> p.registrarDevolucion(HOY.minusDays(1)));
            p.registrarDevolucion(HOY);
            assertThrows(ReglaNegocioException.class, () -> p.registrarDevolucion(HOY));
        }

        @Test
        @DisplayName("normaliza el carné y el código y rechaza datos mal escritos")
        void validaciones() {
            Prestamo p = new Prestamo(318, " l-0045 ", "lit-112", HOY);
            assertEquals("L-0045", p.getCarneBib());
            assertEquals("LIT-112", p.getCodigoLibro());
            assertThrows(DatoInvalidoException.class, () -> new Prestamo(0, "L-0045", "LIT-112", HOY));
            assertThrows(DatoInvalidoException.class, () -> new Prestamo(318, "45", "LIT-112", HOY));
            assertThrows(DatoInvalidoException.class, () -> new Prestamo(318, "L-0045", "LIT112", HOY));
            assertThrows(DatoInvalidoException.class, () -> new Prestamo(318, "L-0045", "LIT-112", null));
        }
    }

    @Nested
    @DisplayName("Libro")
    class LibroTest {

        Libro cecilia() {
            return new Libro("LIT-112", "Cecilia Valdés", "Cirilo Villaverde", 2014, "Letras Cubanas",
                    Categoria.LITERATURA, 3);
        }

        @Test
        @DisplayName("los disponibles son la cantidad menos los prestados")
        void disponibles() {
            Libro l = cecilia();
            l.setEjemplaresPrestados(1);
            assertEquals(2, l.getEjemplaresDisponibles());
            assertTrue(l.sePuedePrestar());
            l.setEjemplaresPrestados(3);
            assertFalse(l.hayEjemplaresDisponibles());
        }

        @Test
        @DisplayName("la cantidad no baja de los prestados")
        void cantidadMinima() {
            Libro l = cecilia();
            l.setEjemplaresPrestados(2);
            assertThrows(DatoInvalidoException.class, () -> l.setCantidadEjemplares(1));
        }

        @Test
        @DisplayName("un libro de consulta no se presta")
        void consulta() {
            Libro l = new Libro("CON-001", "Diccionario", "RAE", 2014, "Espasa", Categoria.CONSULTA, 2);
            assertFalse(l.sePuedePrestar());
        }

        @Test
        @DisplayName("rechaza código, año, cantidad y textos inválidos")
        void invalidos() {
            assertThrows(DatoInvalidoException.class, () -> new Libro("LI-12", "T", "A", 2000, "E", Categoria.CIENCIA, 1));
            assertThrows(DatoInvalidoException.class, () -> new Libro("LIT-112", "T", "A", 1300, "E", Categoria.CIENCIA, 1));
            assertThrows(DatoInvalidoException.class, () -> new Libro("LIT-112", "T", "A", 2000, "E", Categoria.CIENCIA, -1));
            assertThrows(DatoInvalidoException.class, () -> new Libro("LIT-112", "  ", "A", 2000, "E", Categoria.CIENCIA, 1));
            assertThrows(DatoInvalidoException.class, () -> new Libro("LIT-112", "T", "A", 2000, "E", null, 1));
        }

        @Test
        @DisplayName("normaliza el código a mayúsculas sin espacios")
        void normaliza() {
            assertEquals("LIT-112", new Libro(" lit-112 ", "T", "A", 2000, "E", Categoria.LITERATURA, 1).getCodigo());
        }
    }

    @Nested
    @DisplayName("Lector")
    class LectorTest {

        @Test
        @DisplayName("datos válidos; teléfono vacío se guarda como null")
        void valido() {
            Lector l = new Lector("l-0045", "01020367890", "Daniela", "Fernández Cruz", "Viñales", "  ",
                    HOY, EstadoLector.ACTIVO);
            assertEquals("L-0045", l.getCarneBib());
            assertNull(l.getTelefono());
            assertEquals("Daniela Fernández Cruz", l.getNombreCompleto());
            l.suspender();
            assertFalse(l.estaActivo());
        }

        @Test
        @DisplayName("rechaza carné, carné de identidad y teléfono mal escritos")
        void invalidos() {
            assertThrows(DatoInvalidoException.class, () -> new Lector("0045", "01020367890", "A", "B", "C", null, HOY, EstadoLector.ACTIVO));
            assertThrows(DatoInvalidoException.class, () -> new Lector("L-0045", "123", "A", "B", "C", null, HOY, EstadoLector.ACTIVO));
            assertThrows(DatoInvalidoException.class, () -> new Lector("L-0045", "01020367890", "A", "B", "C", "123", HOY, EstadoLector.ACTIVO));
            assertThrows(DatoInvalidoException.class, () -> new Lector("L-0045", "01020367890", "", "B", "C", null, HOY, EstadoLector.ACTIVO));
        }
    }

    @Nested
    @DisplayName("Validar y enumerados")
    class ValidarTest {

        @Test
        @DisplayName("entero convierte el texto o explica el error")
        void entero() {
            assertEquals(318, Validar.entero(" 318 ", "el número"));
            assertThrows(DatoInvalidoException.class, () -> Validar.entero("tres", "el número"));
            assertThrows(DatoInvalidoException.class, () -> Validar.entero("", "el número"));
        }

        @Test
        @DisplayName("texto quita espacios y respeta el máximo")
        void texto() {
            assertEquals("Cecilia Valdés", Validar.texto("  Cecilia   Valdés ", "el título", 150));
            assertThrows(DatoInvalidoException.class, () -> Validar.texto("abcdef", "x", 5));
        }

        @Test
        @DisplayName("las categorías se leen desde el texto de la base de datos")
        void categorias() {
            assertEquals(Categoria.CONSULTA, Categoria.desdeTexto("consulta"));
            assertTrue(Categoria.desdeTexto("Consulta").esConsulta());
            assertThrows(DatoInvalidoException.class, () -> Categoria.desdeTexto("novela"));
            assertEquals(Rol.DIRECTORA, Rol.desdeTexto("directora"));
            assertFalse(Rol.DIRECTORA.puedeOperar());
        }
    }
}
