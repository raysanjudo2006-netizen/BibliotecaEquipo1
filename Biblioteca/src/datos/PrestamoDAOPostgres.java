package datos;

import estructuras.ListaPrestamos;
import excepciones.ElementoNoEncontradoException;
import modelo.Prestamo;
import modelo.Validar;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PrestamoDAOPostgres implements PrestamoDAO {
    private static final String SELECT =
            "SELECT p.num_prestamo, p.carne_bib, p.codigo, p.fecha_prestamo, p.fecha_real_devolucion, "
            + "li.titulo, le.nombre || ' ' || le.apellidos AS nombre_lector "
            + "FROM prestamo p "
            + "JOIN libro li ON li.codigo = p.codigo "
            + "JOIN lector le ON le.carne_bib = p.carne_bib ";

    private final ConexionBD conexion;

    public PrestamoDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public ListaPrestamos cargarActivos() {
        ListaPrestamos lista = new ListaPrestamos();
        String sql = SELECT + "WHERE p.fecha_real_devolucion IS NULL ORDER BY p.num_prestamo";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.insertarFinal(leer(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "cargar los préstamos activos");
        }
    }

    @Override
    public int insertar(String carneBib, String codigoLibro, LocalDate fechaPrestamo) {
        String sql = "INSERT INTO prestamo (fecha_prestamo, codigo, carne_bib) VALUES (?, ?, ?) "
                + "RETURNING num_prestamo";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fechaPrestamo));
            ps.setString(2, Validar.normalizarClave(codigoLibro));
            ps.setString(3, Validar.normalizarClave(carneBib));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "registrar el préstamo");
        }
    }

    @Override
    public void registrarDevolucion(int numero, LocalDate fechaDevolucion) {
        String sql = "UPDATE prestamo SET fecha_real_devolucion = ? "
                + "WHERE num_prestamo = ? AND fecha_real_devolucion IS NULL";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fechaDevolucion));
            ps.setInt(2, numero);
            if (ps.executeUpdate() == 0) {
                throw new ElementoNoEncontradoException("No hay ningún préstamo activo con el número "
                        + numero + " en la base de datos.");
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "registrar la devolución");
        }
    }

    @Override
    public List<Prestamo> historialDeLector(String carneBib) {
        List<Prestamo> historial = new ArrayList<>();
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE p.carne_bib = ? ORDER BY p.num_prestamo DESC")) {
            ps.setString(1, Validar.normalizarClave(carneBib));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    historial.add(leer(rs));
                }
            }
            return historial;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "leer el historial del lector");
        }
    }

    private static Prestamo leer(ResultSet rs) throws SQLException {
        Date devolucion = rs.getDate("fecha_real_devolucion");
        Prestamo p = new Prestamo(
                rs.getInt("num_prestamo"),
                rs.getString("carne_bib"),
                rs.getString("codigo"),
                rs.getDate("fecha_prestamo").toLocalDate(),
                devolucion == null ? null : devolucion.toLocalDate());
        p.setTituloLibro(rs.getString("titulo"));
        p.setNombreLector(rs.getString("nombre_lector"));
        return p;
    }
}
