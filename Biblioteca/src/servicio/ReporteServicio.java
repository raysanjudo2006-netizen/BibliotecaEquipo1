package servicio;

import datos.ReporteDAO;
import modelo.TablaReporte;
import modelo.Validar;

import java.time.Clock;
import java.time.LocalDate;

public class ReporteServicio {
    public enum TipoReporte {
        ATRASADOS("Préstamos atrasados"),
        MOROSOS("Lectores morosos"),
        TOTAL_ACTIVOS("Total de préstamos activos"),
        DISPONIBLES("Libros disponibles para préstamo a domicilio"),
        MAS_PRESTADOS("Los 5 libros más prestados"),
        POR_CATEGORIA("Préstamos por categoría y estado");

        private final String etiqueta;

        TipoReporte(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public boolean usaFecha() {
            return this == ATRASADOS || this == MOROSOS || this == POR_CATEGORIA;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private final ReporteDAO reporteDAO;
    private final Clock reloj;

    public ReporteServicio(ReporteDAO reporteDAO, Clock reloj) {
        this.reporteDAO = Validar.noNulo(reporteDAO, "el acceso a reportes");
        this.reloj = Validar.noNulo(reloj, "el reloj");
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    public TablaReporte generar(TipoReporte tipo, LocalDate fecha) {
        Validar.noNulo(tipo, "el reporte");
        LocalDate dia = fecha == null ? hoy() : fecha;
        switch (tipo) {
            case ATRASADOS:
                return reporteDAO.prestamosAtrasados(dia);
            case MOROSOS:
                return reporteDAO.lectoresMorosos(dia);
            case TOTAL_ACTIVOS:
                TablaReporte total = new TablaReporte("Total de préstamos activos", "Préstamos activos");
                total.agregarFila(String.valueOf(reporteDAO.totalPrestamosActivos()));
                return total;
            case DISPONIBLES:
                return reporteDAO.librosDisponibles();
            case MAS_PRESTADOS:
                return reporteDAO.librosMasPrestados(5);
            case POR_CATEGORIA:
                return reporteDAO.prestamosPorCategoria(dia);
            default:
                throw new IllegalArgumentException("Reporte desconocido: " + tipo);
        }
    }
}
