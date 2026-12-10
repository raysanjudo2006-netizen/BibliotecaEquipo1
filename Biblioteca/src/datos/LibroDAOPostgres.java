package datos;

import excepciones.ElementoNoEncontradoException;
import modelo.Categoria;
import modelo.Libro;
import modelo.Validar;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LibroDAOPostgres implements LibroDAO {
    private static final String SELECT =
            "SELECT codigo, titulo, autor, anio_edicion, editorial, categoria, "
            + "cantidad_ejemplares, activo FROM libro ";

    private final ConexionBD conexion;

    public LibroDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<Libro> listar() {
        List<Libro> libros = new ArrayList<>();
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY codigo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                libros.add(leer(rs));
            }
            Map<String, Integer> prestados = contarPrestadosActivos(c);
            for (Libro libro : libros) {
                libro.setEjemplaresPrestados(prestados.getOrDefault(libro.getCodigo(), 0));
            }
            return libros;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "leer los libros");
        }
    }

    @Override
    public Optional<Libro> buscar(String codigo) {
        String cod = Validar.normalizarClave(codigo);
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE codigo = ?")) {
            ps.setString(1, cod);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Libro libro = leer(rs);
                libro.setEjemplaresPrestados(contarPrestadosActivos(c, cod));
                return Optional.of(libro);
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "buscar el libro");
        }
    }

    @Override
    public void insertar(Libro libro) {
        String sql = "INSERT INTO libro (codigo, titulo, autor, anio_edicion, editorial, categoria, "
                + "cantidad_ejemplares, activo) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libro.getCodigo());
            ps.setString(2, libro.getTitulo());
            ps.setString(3, libro.getAutor());
            ps.setInt(4, libro.getAnioEdicion());
            ps.setString(5, libro.getEditorial());
            ps.setString(6, libro.getCategoria().getValorBD());
            ps.setInt(7, libro.getCantidadEjemplares());
            ps.setBoolean(8, libro.isActivo());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "guardar el libro");
        }
    }

    @Override
    public void actualizar(Libro libro) {
        String sql = "UPDATE libro SET titulo = ?, autor = ?, anio_edicion = ?, editorial = ?, "
                + "categoria = ?, cantidad_ejemplares = ? WHERE codigo = ?";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, libro.getTitulo());
            ps.setString(2, libro.getAutor());
            ps.setInt(3, libro.getAnioEdicion());
            ps.setString(4, libro.getEditorial());
            ps.setString(5, libro.getCategoria().getValorBD());
            ps.setInt(6, libro.getCantidadEjemplares());
            ps.setString(7, libro.getCodigo());
            if (ps.executeUpdate() == 0) {
                throw new ElementoNoEncontradoException("No existe ningún libro con el código " + libro.getCodigo() + ".");
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "modificar el libro");
        }
    }

    @Override
    public void darDeBaja(String codigo) {
        String cod = Validar.normalizarClave(codigo);
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE libro SET activo = FALSE WHERE codigo = ?")) {
            ps.setString(1, cod);
            if (ps.executeUpdate() == 0) {
                throw new ElementoNoEncontradoException("No existe ningún libro con el código " + cod + ".");
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "dar de baja el libro");
        }
    }

    private static Map<String, Integer> contarPrestadosActivos(Connection c) throws SQLException {
        Map<String, Integer> conteo = new HashMap<>();
        String sql = "SELECT codigo FROM prestamo WHERE fecha_real_devolucion IS NULL";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String codigo = rs.getString("codigo");
                conteo.put(codigo, conteo.getOrDefault(codigo, 0) + 1);
            }
        }
        return conteo;
    }

    private static int contarPrestadosActivos(Connection c, String codigo) throws SQLException {
        int total = 0;
        String sql = "SELECT num_prestamo FROM prestamo WHERE codigo = ? AND fecha_real_devolucion IS NULL";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    total++;
                }
            }
        }
        return total;
    }

    private static Libro leer(ResultSet rs) throws SQLException {
        Libro libro = new Libro(
                rs.getString("codigo"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getInt("anio_edicion"),
                rs.getString("editorial"),
                Categoria.desdeTexto(rs.getString("categoria")),
                rs.getInt("cantidad_ejemplares"));
        libro.setActivo(rs.getBoolean("activo"));
        return libro;
    }
}
