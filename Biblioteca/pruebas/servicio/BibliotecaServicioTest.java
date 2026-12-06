package servicio;

import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import modelo.Categoria;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Libro;
import modelo.Prestamo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Lógica del negocio con DAO en memoria y fecha fija (18/11/2026)")
class BibliotecaServicioTest {

    DatosEnMemoria datos;
    BibliotecaServicio servicio;

    @BeforeEach
    void preparar() {
        datos = DatosEnMemoria.ejemploDelEnunciado();
        servicio = datos.servicio();
    }

    @Nested
    @DisplayName("Arranque y suspensión automática")
    class Arranque {

        @Test
        @DisplayName("iniciar reconstruye la lista con los préstamos activos en orden")
        void reconstruye() {
            assertEquals(7, servicio.totalPrestamosActivos());
            assertEquals("[311 | L-0072] -> [312 | L-0031] -> [313 | L-0012] -> [314 | L-0045] -> "
                    + "[315 | L-0023] -> [316 | L-0012] -> [317 | L-0012] -> null", servicio.getLista().toString());
        }

        @Test
        @DisplayName("al iniciar se suspende a quien tenga un atraso de más de 30 días")
        void suspendeAlIniciar() {
            datos.lectores.get("L-0072").reactivar();
            BibliotecaServicio nuevo = new BibliotecaServicio(datos.libroDAO, datos.lectorDAO, datos.prestamoDAO,
                    java.time.Clock.fixed(DatosEnMemoria.HOY.atStartOfDay(DatosEnMemoria.ZONA).toInstant(), DatosEnMemoria.ZONA));
            assertEquals(1, nuevo.iniciar());
            assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0072").getEstado());
            assertEquals(EstadoLector.ACTIVO, datos.lectores.get("L-0031").getEstado());
        }

        @Test
        @DisplayName("21 días después, L-0031 (préstamo 312) llega a 31 días de atraso y se suspende")
        void suspendeConElTiempo() {
            BibliotecaServicio despues = datos.servicio(21);
            assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0031").getEstado());
            assertEquals(0, despues.aplicarSuspensiones());
        }

        @Test
        @DisplayName("20 días después, L-0031 tiene 30 días de atraso exactos y sigue activo")
        void treintaDiasNoSuspende() {
            datos.servicio(20);
            assertEquals(EstadoLector.ACTIVO, datos.lectores.get("L-0031").getEstado());
        }
    }

    @Nested
    @DisplayName("Ejemplo del enunciado: préstamo 318")
    class Ejemplo318 {

        @Test
        @DisplayName("L-0045 + LIT-112 crea el 318 al final, vence a los 15 días y deja 1 disponible")
        void registrar() {
            assertEquals(1, servicio.getLista().contarPorLector("L-0045"));
            assertEquals(2, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());

            Prestamo p = servicio.registrarPrestamo("L-0045", "LIT-112");

            assertEquals(318, p.getNumero());
            assertEquals(DatosEnMemoria.HOY.plusDays(15), p.getFechaPrevistaDevolucion());
            Prestamo[] arreglo = servicio.getLista().aArreglo();
            assertEquals(318, arreglo[arreglo.length - 1].getNumero());
            assertEquals(8, servicio.totalPrestamosActivos());
            assertEquals(318, servicio.getUltimoInsertado());
            assertEquals(1, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
        }

        @Test
        @DisplayName("al devolver el 318 el nodo sale de la lista, se guarda la fecha y vuelven 2 disponibles")
        void devolver() {
            servicio.registrarPrestamo("L-0045", "LIT-112");
            Prestamo devuelto = servicio.registrarDevolucion(318);

            assertFalse(servicio.getLista().contiene(318));
            assertEquals(7, servicio.totalPrestamosActivos());
            assertEquals(DatosEnMemoria.HOY, devuelto.getFechaRealDevolucion());
            assertTrue(datos.prestamos.stream().anyMatch(x -> x.getNumero() == 318 && x.estaDevuelto()));
            assertEquals(2, servicio.buscarLibro("LIT-112").getEjemplaresDisponibles());
        }

        @Test
        @DisplayName("si la base de datos falla al devolver, el nodo NO se elimina de la lista")
        void devolverConFalloDeBD() {
            datos.fallarAlDevolver = true;
            assertThrows(AccesoDatosException.class, () -> servicio.registrarDevolucion(314));
            assertTrue(servicio.getLista().contiene(314));
            assertEquals(7, servicio.totalPrestamosActivos());
        }

        @Test
        @DisplayName("no se puede devolver un préstamo que no está en la lista")
        void devolverInexistente() {
            assertThrows(ElementoNoEncontradoException.class, () -> servicio.registrarDevolucion(999));
            assertThrows(DatoInvalidoException.class, () -> servicio.registrarDevolucion(0));
        }
    }

    @Nested
    @DisplayName("Consultas sobre la lista")
    class Consultas {

        @Test
        @DisplayName("préstamos de un lector")
        void deLector() {
            assertEquals(3, servicio.prestamosDeLector("L-0012").tamano());
            assertTrue(servicio.prestamosDeLector("L-0058").estaVacia());
            assertThrows(ElementoNoEncontradoException.class, () -> servicio.prestamosDeLector("L-9999"));
        }

        @Test
        @DisplayName("atrasados a hoy y a otras fechas")
        void atrasados() {
            assertEquals("[311 | L-0072] -> [312 | L-0031] -> null",
                    servicio.prestamosAtrasados(DatosEnMemoria.HOY).toString());
            assertEquals(7, servicio.prestamosAtrasados(DatosEnMemoria.HOY.plusDays(30)).tamano());
        }

        @Test
        @DisplayName("historial completo del lector")
        void historial() {
            assertEquals(2, servicio.historialDeLector("L-0045").size());
        }
    }

    @Nested
    @DisplayName("Libros")
    class Libros {

        @Test
        @DisplayName("no se da de baja un libro con ejemplares prestados")
        void bajaConPrestamos() {
            assertThrows(ReglaNegocioException.class, () -> servicio.darDeBajaLibro("LIT-112"));
            assertTrue(datos.libros.get("LIT-112").isActivo());
        }

        @Test
        @DisplayName("baja lógica de un libro sin préstamos; después no se presta ni se da de baja otra vez")
        void bajaLogica() {
            servicio.darDeBajaLibro("LIT-205");
            assertFalse(datos.libros.get("LIT-205").isActivo());
            assertNotNull(datos.libros.get("LIT-205"));
            assertThrows(ReglaNegocioException.class, () -> servicio.registrarPrestamo("L-0045", "LIT-205"));
            assertThrows(ReglaNegocioException.class, () -> servicio.darDeBajaLibro("LIT-205"));
        }

        @Test
        @DisplayName("la cantidad no puede quedar por debajo de los prestados")
        void reducirCantidad() {
            Libro menos = new Libro("LIT-112", "Cecilia Valdés", "Cirilo Villaverde", 2014, "Letras Cubanas",
                    Categoria.LITERATURA, 0);
            assertThrows(ReglaNegocioException.class, () -> servicio.modificarLibro(menos));
            Libro igual = new Libro("LIT-112", "Cecilia Valdés", "Cirilo Villaverde", 2014, "Letras Cubanas",
                    Categoria.LITERATURA, 1);
            servicio.modificarLibro(igual);
            assertEquals(1, datos.libros.get("LIT-112").getCantidadEjemplares());
        }

        @Test
        @DisplayName("no se repite el código de un libro")
        void duplicado() {
            Libro otro = new Libro("LIT-112", "Otro", "Otro", 2000, "Otra", Categoria.CIENCIA, 1);
            assertThrows(DatoInvalidoException.class, () -> servicio.registrarLibro(otro));
            servicio.registrarLibro(new Libro("CIE-100", "Nuevo", "Autor", 2020, "Editorial", Categoria.CIENCIA, 2));
            assertEquals(2, servicio.buscarLibro("CIE-100").getEjemplaresDisponibles());
        }
    }

    @Nested
    @DisplayName("Lectores")
    class Lectores {

        Lector nuevo(String carne, String ci) {
            return new Lector(carne, ci, "Ana", "Pérez", "Viñales", "48790000", DatosEnMemoria.HOY, EstadoLector.ACTIVO);
        }

        @Test
        @DisplayName("no se repite el carné de la biblioteca ni el de identidad")
        void duplicados() {
            assertThrows(DatoInvalidoException.class, () -> servicio.registrarLector(nuevo("L-0045", "99999999999")));
            assertThrows(DatoInvalidoException.class, () -> servicio.registrarLector(nuevo("L-0100", "01020367890")));
            servicio.registrarLector(nuevo("L-0100", "99999999999"));
            assertTrue(datos.lectores.containsKey("L-0100"));
        }

        @Test
        @DisplayName("modificar no cambia el estado ni permite un carné de identidad ajeno")
        void modificar() {
            Lector cambiado = new Lector("L-0072", "70060898765", "Osvaldo", "Pérez Valdés", "Nueva dirección",
                    null, DatosEnMemoria.HOY, EstadoLector.ACTIVO);
            servicio.modificarLector(cambiado);
            assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0072").getEstado());
            Lector ajeno = new Lector("L-0072", "01020367890", "Osvaldo", "Pérez Valdés", "X",
                    null, DatosEnMemoria.HOY, EstadoLector.ACTIVO);
            assertThrows(DatoInvalidoException.class, () -> servicio.modificarLector(ajeno));
        }

        @Test
        @DisplayName("reactivar: no mientras tenga un atraso de más de 30 días; sí después de devolver")
        void reactivar() {
            assertThrows(ReglaNegocioException.class, () -> servicio.reactivarLector("L-0072"));
            servicio.registrarDevolucion(311);
            servicio.reactivarLector("L-0072");
            assertEquals(EstadoLector.ACTIVO, datos.lectores.get("L-0072").getEstado());
            assertThrows(ReglaNegocioException.class, () -> servicio.reactivarLector("L-0072"));
        }

        @Test
        @DisplayName("suspender a mano, y no dos veces")
        void suspender() {
            servicio.suspenderLector("L-0058");
            assertEquals(EstadoLector.SUSPENDIDO, datos.lectores.get("L-0058").getEstado());
            assertThrows(ReglaNegocioException.class, () -> servicio.suspenderLector("L-0058"));
        }
    }
}
