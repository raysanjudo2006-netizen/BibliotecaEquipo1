package datos;

import estructuras.ListaPrestamos;
import modelo.Prestamo;

import java.time.LocalDate;
import java.util.List;

public interface PrestamoDAO {
    ListaPrestamos cargarActivos();

    int insertar(String carneBib, String codigoLibro, LocalDate fechaPrestamo);

    void registrarDevolucion(int numero, LocalDate fechaDevolucion);

    List<Prestamo> historialDeLector(String carneBib);
}
