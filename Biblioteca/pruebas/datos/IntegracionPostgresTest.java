package datos;

import estructuras.ListaPrestamos;
import excepciones.DatoInvalidoException;
import excepciones.ReglaNegocioException;
import modelo.Prestamo;
import modelo.Usuario;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import servicio.AutenticacionServicio;
import servicio.BibliotecaServicio;
import servicio.ReporteServicio;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Integración con PostgreSQL (solo con BIBLIOTECA_IT=1)")
class IntegracionPostgresTest {

    static ConexionBD conexion;

    @BeforeAll
    static void comprobar() throws Exception {
        Assumptions.assumeTrue("1".equals(System.getenv("BIBLIOTECA_IT")),
                "Prueba de integración desactivada: defina BIBLIOTECA_IT=1 para ejecutarla.");
        conexion = ConexionBD.desdeConfiguracion();
        conexion.probar();
    }

    @BeforeEach
    void recargar() throws Exception {
        cargarScripts();
    }

    @AfterAll
    static void dejarLimpio() throws Exception {
        if ("1".equals(System.getenv("BIBLIOTECA_IT"))) {
            cargarScripts();
        }
    }

    static void cargarScripts() {
        InstaladorBD.desde(conexion).cargarScripts(null);
    }

    BibliotecaServicio servicio() {
        BibliotecaServicio s = new BibliotecaServicio(new LibroDAOPostgres(conexion), new LectorDAOPostgres(conexion),
                new PrestamoDAOPostgres(conexion), Clock.systemDefaultZone());
        s.iniciar();
        return s;
    }

    @Test
    @DisplayName("el asistente crea una base nueva, carga los scripts y no la duplica")
    void instaladorCreaBaseNueva() throws Exception {
        InstaladorBD actual = InstaladorBD.desde(conexion);
        InstaladorBD nueva = new InstaladorBD(actual.getServidor(), String.valueOf(actual.getPuerto()),
                "biblioteca_prueba_it", actual.getUsuario(), actual.getContrasena());
        ConexionBD administracion = new ConexionBD("jdbc:postgresql://" + actual.getServidor() + ":"
                + actual.getPuerto() + "/postgres", actual.getUsuario(), actual.getContrasena());
        try (Connection cn = administracion.abrir(); Statement st = cn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS biblioteca_prueba_it");
        }
        try {
            assertTrue(nueva.crearBase());
            assertFalse(nueva.crearBase());
            nueva.cargarScripts(null);
            nueva.verificar();
            assertEquals(7, new PrestamoDAOPostgres(nueva.conexion()).cargarActivos().tamano());
        } finally {
            try (Connection cn = administracion.abrir(); Statement st = cn.createStatement()) {
                st.execute("DROP DATABASE IF EXISTS biblioteca_prueba_it");
            }
        }
    }

    @Test
    @DisplayName("la lista se reconstruye desde PostgreSQL con los préstamos 311 a 317")
    void reconstruye() {
        ListaPrestamos lista = new PrestamoDAOPostgres(conexion).cargarActivos();
        assertEquals(7, lista.tamano());
        assertEquals(311, lista.getCabeza().getDato().getNumero());
        assertEquals(317, lista.aArreglo()[6].getNumero());
    }

    @Test
    @DisplayName("ejemplo completo: 318 al final, disponibles 2 → 1 → 2, y se reconstruye igual al reiniciar")
    void ejemplo318() {
        BibliotecaServicio s = servicio();
        assertEquals(2, s.buscarLibro("LIT-112").getEjemplaresDisponibles());
        Prestamo p = s.registrarPrestamo("L-0045", "LIT-112");
        assertEquals(318, p.getNumero());
        assertEquals(1, s.buscarLibro("LIT-112").getEjemplaresDisponibles());
        assertEquals(s.getLista().toString(), servicio().getLista().toString());
        s.registrarDevolucion(318);
        assertEquals(2, s.buscarLibro("LIT-112").getEjemplaresDisponibles());
        assertEquals(7, servicio().totalPrestamosActivos());
    }

    @Test
    @DisplayName("el número de préstamo es la llave: tras devolverlo, el mismo libro se presta otra vez con el número siguiente")
    void numeroEsLaLlave() {
        BibliotecaServicio s = servicio();
        assertEquals(318, s.registrarPrestamo("L-0045", "LIT-112").getNumero());
        s.registrarDevolucion(318);
        assertEquals(319, s.registrarPrestamo("L-0045", "LIT-112").getNumero());
    }

    @Test
    @DisplayName("el trigger rechaza un libro de consulta sin gastar el número 318")
    void triggerNoGastaNumero() {
        PrestamoDAO dao = new PrestamoDAOPostgres(conexion);
        assertThrows(ReglaNegocioException.class,
                () -> dao.insertar("L-0045", "CON-001", java.time.LocalDate.now()));
        assertThrows(ReglaNegocioException.class,
                () -> dao.insertar("L-0072", "LIT-205", java.time.LocalDate.now()));
        assertEquals(318, dao.insertar("L-0045", "LIT-112", java.time.LocalDate.now()));
    }

    @Test
    @DisplayName("el lector con más de 30 días de atraso está suspendido y los duplicados se traducen")
    void suspendidoYDuplicados() {
        assertEquals("Suspendido", new LectorDAOPostgres(conexion).buscar("L-0072").orElseThrow().getEstado().getEtiqueta());
        assertThrows(DatoInvalidoException.class, () -> new LibroDAOPostgres(conexion).insertar(
                new modelo.Libro("LIT-112", "X", "Y", 2000, "Z", modelo.Categoria.LITERATURA, 1)));
    }

    @Test
    @DisplayName("inicio de sesión real y reportes")
    void sesionYReportes() {
        Usuario u = new AutenticacionServicio(new UsuarioDAOPostgres(conexion)).iniciarSesion("directora", "directora2026");
        assertEquals("directora", u.getNombreUsuario());
        ReporteServicio r = new ReporteServicio(new ReporteDAOPostgres(conexion), Clock.systemDefaultZone());
        assertEquals(2, r.generar(ReporteServicio.TipoReporte.ATRASADOS, null).cantidadFilas());
        assertEquals("7", r.generar(ReporteServicio.TipoReporte.TOTAL_ACTIVOS, null).getFilas().get(0)[0]);
    }
}
