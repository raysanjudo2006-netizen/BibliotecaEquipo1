package servicio;

import datos.ConexionBD;
import datos.InstaladorBD;
import datos.ReporteDAOPostgres;
import modelo.TablaReporte;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.Clock;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Casos de prueba funcionales del CU-04 Consultar reportes de préstamos (con PostgreSQL, BIBLIOTECA_IT=1)")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaReportesPrestamosTest {

    static ReporteServicio reportes;

    @BeforeAll
    static void preparar() {
        Assumptions.assumeTrue("1".equals(System.getenv("BIBLIOTECA_IT")),
                "Casos del CU-04 desactivados: defina BIBLIOTECA_IT=1 para ejecutarlos con PostgreSQL.");
        ConexionBD conexion = ConexionBD.desdeConfiguracion();
        InstaladorBD.desde(conexion).cargarScripts(null);
        reportes = new ReporteServicio(new ReporteDAOPostgres(conexion), Clock.systemDefaultZone());
    }

    static String columna(TablaReporte t, int columna) {
        StringBuilder sb = new StringBuilder();
        for (String[] fila : t.getFilas()) {
            sb.append(sb.length() == 0 ? "" : ",").append(fila[columna]);
        }
        return sb.toString();
    }

    @Test
    @DisplayName("CP04.1 Reporte de préstamos atrasados a la fecha de hoy")
    void cp1Atrasados() {
        TablaReporte t = reportes.generar(ReporteServicio.TipoReporte.ATRASADOS, LocalDate.now());
        assertEquals("311,312", columna(t, 0));
        assertEquals("35,10", columna(t, 6));
    }

    @Test
    @DisplayName("CP04.2 Reporte del total de préstamos activos")
    void cp3Total() {
        assertEquals("7", reportes.generar(ReporteServicio.TipoReporte.TOTAL_ACTIVOS, null).getFilas().get(0)[0]);
    }

    @Test
    @DisplayName("CP04.3 Reporte de libros disponibles para préstamo a domicilio")
    void cp4Disponibles() {
        TablaReporte t = reportes.generar(ReporteServicio.TipoReporte.DISPONIBLES, null);
        assertEquals(9, t.cantidadFilas());
        assertTrue(columna(t, 0).contains("LIT-112"));
        assertTrue(!columna(t, 0).contains("CON-001") && !columna(t, 0).contains("INF-024"));
    }

    @Test
    @DisplayName("CP04.4 Reporte de los 5 libros más prestados")
    void cp5MasPrestados() {
        TablaReporte t = reportes.generar(ReporteServicio.TipoReporte.MAS_PRESTADOS, null);
        assertEquals("LIT-112", t.getFilas().get(0)[0]);
        assertEquals("3", t.getFilas().get(0)[2]);
        assertEquals(5, t.cantidadFilas());
    }

    @Test
    @DisplayName("CP04.5 Reporte de préstamos por categoría y estado")
    void cp6PorCategoria() {
        TablaReporte t = reportes.generar(ReporteServicio.TipoReporte.POR_CATEGORIA, LocalDate.now());
        assertEquals("ciencia,historia,infantil,literatura", columna(t, 0));
    }

    @Test
    @DisplayName("CP04.6 Reporte sin fecha: se usa la fecha de hoy")
    void cp7SinFecha() {
        assertEquals(columna(reportes.generar(ReporteServicio.TipoReporte.ATRASADOS, LocalDate.now()), 0),
                columna(reportes.generar(ReporteServicio.TipoReporte.ATRASADOS, null), 0));
    }
}
