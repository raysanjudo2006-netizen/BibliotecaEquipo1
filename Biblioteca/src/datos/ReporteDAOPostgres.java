package datos;

import modelo.TablaReporte;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ReporteDAOPostgres implements ReporteDAO {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConexionBD conexion;

    public ReporteDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public TablaReporte prestamosAtrasados(LocalDate fecha) {
        String sql = "SELECT p.num_prestamo, p.carne_bib, le.nombre || ' ' || le.apellidos, "
                + "p.codigo, li.titulo, p.fecha_prestamo + 15, ?::date - (p.fecha_prestamo + 15) "
                + "FROM prestamo p JOIN lector le ON le.carne_bib = p.carne_bib "
                + "JOIN libro li ON li.codigo = p.codigo "
                + "WHERE p.fecha_real_devolucion IS NULL AND ?::date > p.fecha_prestamo + 15 "
                + "ORDER BY 7 DESC, p.num_prestamo";
        TablaReporte t = new TablaReporte("Préstamos atrasados al " + FECHA.format(fecha),
                "N.º préstamo", "Carné", "Lector", "Código", "Título", "Fecha prevista", "Días de atraso");
        return llenar(t, sql, "consultar los préstamos atrasados", Date.valueOf(fecha), Date.valueOf(fecha));
    }

    @Override
    public int totalPrestamosActivos() {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM prestamo WHERE fecha_real_devolucion IS NULL");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "contar los préstamos activos");
        }
    }

    @Override
    public TablaReporte lectoresMorosos(LocalDate fecha) {
        String sql = "SELECT le.carne_bib, le.nombre || ' ' || le.apellidos, le.estado, COUNT(*), "
                + "MAX(?::date - (p.fecha_prestamo + 15)) "
                + "FROM prestamo p JOIN lector le ON le.carne_bib = p.carne_bib "
                + "WHERE p.fecha_real_devolucion IS NULL AND ?::date > p.fecha_prestamo + 15 "
                + "GROUP BY le.carne_bib ORDER BY 5 DESC";
        TablaReporte t = new TablaReporte("Lectores morosos al " + FECHA.format(fecha),
                "Carné", "Lector", "Estado", "Préstamos atrasados", "Mayor atraso (días)");
        return llenar(t, sql, "consultar los lectores morosos", Date.valueOf(fecha), Date.valueOf(fecha));
    }

    @Override
    public TablaReporte librosDisponibles() {
        String sql = "SELECT codigo, titulo, autor, categoria, cantidad_ejemplares, ejemplares_disponibles "
                + "FROM v_libro_disponibilidad "
                + "WHERE activo AND categoria <> 'consulta' AND ejemplares_disponibles > 0 "
                + "ORDER BY categoria, titulo";
        TablaReporte t = new TablaReporte("Libros con ejemplares disponibles para préstamo a domicilio",
                "Código", "Título", "Autor", "Categoría", "Ejemplares", "Disponibles");
        return llenar(t, sql, "consultar los libros disponibles");
    }

    @Override
    public TablaReporte librosMasPrestados(int cantidad) {
        String sql = "SELECT l.codigo, l.titulo, COUNT(p.num_prestamo) "
                + "FROM libro l JOIN prestamo p ON p.codigo = l.codigo "
                + "GROUP BY l.codigo ORDER BY 3 DESC, l.codigo LIMIT ?";
        TablaReporte t = new TablaReporte("Los " + cantidad + " libros más prestados",
                "Código", "Título", "Veces prestado");
        return llenar(t, sql, "consultar los libros más prestados", cantidad);
    }

    @Override
    public TablaReporte prestamosPorCategoria(LocalDate fecha) {
        String sql = "SELECT l.categoria, "
                + "COUNT(*) FILTER (WHERE p.fecha_real_devolucion IS NULL AND ?::date <= p.fecha_prestamo + 15), "
                + "COUNT(*) FILTER (WHERE p.fecha_real_devolucion IS NULL AND ?::date > p.fecha_prestamo + 15), "
                + "COUNT(*) FILTER (WHERE p.fecha_real_devolucion IS NOT NULL), COUNT(*) "
                + "FROM prestamo p JOIN libro l ON l.codigo = p.codigo "
                + "GROUP BY l.categoria ORDER BY l.categoria";
        TablaReporte t = new TablaReporte("Préstamos por categoría y estado",
                "Categoría", "Activos", "Atrasados", "Devueltos", "Total");
        return llenar(t, sql, "consultar los préstamos por categoría", Date.valueOf(fecha), Date.valueOf(fecha));
    }

    private TablaReporte llenar(TablaReporte tabla, String sql, String accion, Object... parametros) {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                int columnas = tabla.getColumnas().length;
                while (rs.next()) {
                    String[] fila = new String[columnas];
                    for (int i = 0; i < columnas; i++) {
                        fila[i] = texto(rs.getObject(i + 1));
                    }
                    tabla.agregarFila(fila);
                }
            }
            return tabla;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, accion);
        }
    }

    private static String texto(Object valor) {
        if (valor == null) {
            return "—";
        }
        if (valor instanceof Date d) {
            return FECHA.format(d.toLocalDate());
        }
        return valor.toString();
    }
}
