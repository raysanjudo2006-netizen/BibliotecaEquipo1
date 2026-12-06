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

@DisplayName("Casos de prueba funcionales del CU-05 Consultar lectores morosos (con PostgreSQL, BIBLIOTECA_IT=1)")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaLectoresMorososTest {

    static ReporteServicio reportes;

    @BeforeAll
    static void preparar() {
        Assumptions.assumeTrue("1".equals(System.getenv("BIBLIOTECA_IT")),
                "Casos del CU10 desactivados: defina BIBLIOTECA_IT=1 para ejecutarlos con PostgreSQL.");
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
    @DisplayName("CP05.1 Reporte de lectores morosos")
    void cp1Morosos() {
        TablaReporte t = reportes.generar(ReporteServicio.TipoReporte.MOROSOS, LocalDate.now());
        assertEquals("L-0072,L-0031", columna(t, 0));
        assertEquals("suspendido,activo", columna(t, 2));
    }

    @Test
    @DisplayName("CP05.2 Lectores morosos sin fecha: se usa la de hoy")
    void cp2SinFecha() {
        assertEquals(columna(reportes.generar(ReporteServicio.TipoReporte.MOROSOS, LocalDate.now()), 0),
                columna(reportes.generar(ReporteServicio.TipoReporte.MOROSOS, null), 0));
    }

    @Test
    @DisplayName("CP05.3 Ningún lector moroso a una fecha pasada")
    void cp3SinMorosos() {
        assertEquals(0, reportes.generar(ReporteServicio.TipoReporte.MOROSOS, LocalDate.now().minusDays(40)).cantidadFilas());
    }
}
