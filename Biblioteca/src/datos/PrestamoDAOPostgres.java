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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PrestamoDAOPostgres implements PrestamoDAO {
    private static final String SELECT =
            "SELECT num_prestamo, carne_bib, codigo, fecha_prestamo, fecha_real_devolucion "
            + "FROM prestamo ";

    private final ConexionBD conexion;

    public PrestamoDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public ListaPrestamos cargarActivos() {
        ListaPrestamos lista = new ListaPrestamos();
        String sql = SELECT + "WHERE fecha_real_devolucion IS NULL ORDER BY num_prestamo";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            Map<String, String> titulos = cargarTitulosLibros(c);
            Map<String, String> lectores = cargarNombresLectores(c);
            while (rs.next()) {
                lista.insertarFinal(leer(rs, titulos, lectores));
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
        String carne = Validar.normalizarClave(carneBib);
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE carne_bib = ? ORDER BY num_prestamo DESC")) {
            ps.setString(1, carne);
            Map<String, String> titulos = cargarTitulosLibros(c);
            Map<String, String> lectores = cargarNombresLectores(c);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    historial.add(leer(rs, titulos, lectores));
                }
            }
            return historial;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "leer el historial del lector");
        }
    }

    private static Map<String, String> cargarTitulosLibros(Connection c) throws SQLException {
        Map<String, String> titulos = new HashMap<>();
        String sql = "SELECT codigo, titulo FROM libro";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                titulos.put(rs.getString("codigo"), rs.getString("titulo"));
            }
        }
        return titulos;
    }

    private static Map<String, String> cargarNombresLectores(Connection c) throws SQLException {
        Map<String, String> nombres = new HashMap<>();
        String sql = "SELECT carne_bib, nombre, apellidos FROM lector";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                nombres.put(rs.getString("carne_bib"),
                        rs.getString("nombre") + " " + rs.getString("apellidos"));
            }
        }
        return nombres;
    }

    private static Prestamo leer(ResultSet rs, Map<String, String> titulos, Map<String, String> lectores)
            throws SQLException {
        Date devolucion = rs.getDate("fecha_real_devolucion");
        String codigo = rs.getString("codigo");
        String carne = rs.getString("carne_bib");
        Prestamo p = new Prestamo(
                rs.getInt("num_prestamo"),
                carne,
                codigo,
                rs.getDate("fecha_prestamo").toLocalDate(),
                devolucion == null ? null : devolucion.toLocalDate());
        p.setTituloLibro(titulos.getOrDefault(codigo, ""));
        p.setNombreLector(lectores.getOrDefault(carne, ""));
        return p;
    }
}
