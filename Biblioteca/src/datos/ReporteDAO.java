package datos;

import modelo.TablaReporte;

import java.time.LocalDate;

public interface ReporteDAO {
    TablaReporte prestamosAtrasados(LocalDate fecha);

    int totalPrestamosActivos();

    TablaReporte lectoresMorosos(LocalDate fecha);

    TablaReporte librosDisponibles();

    TablaReporte librosMasPrestados(int cantidad);

    TablaReporte prestamosPorCategoria(LocalDate fecha);
}
