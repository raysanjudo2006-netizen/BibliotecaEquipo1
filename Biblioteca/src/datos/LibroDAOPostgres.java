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
import java.util.List;
import java.util.Optional;

public class LibroDAOPostgres implements LibroDAO {
    private static final String SELECT =
            "SELECT codigo, titulo, autor, anio_edicion, editorial, categoria, "
            + "cantidad_ejemplares, activo, ejemplares_prestados FROM v_libro_disponibilidad ";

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
            return libros;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "leer los libros");
        }
    }

    @Override
    public Optional<Libro> buscar(String codigo) {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE codigo = ?")) {
            ps.setString(1, Validar.normalizarClave(codigo));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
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

    private static Libro leer(ResultSet rs) throws SQLException {
        Libro libro = new Libro(
                rs.getString("codigo"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getInt("anio_edicion"),
                rs.getString("editorial"),
                Categoria.desdeTexto(rs.getString("categoria")),
                rs.getInt("cantidad_ejemplares"));
        libro.setEjemplaresPrestados(rs.getInt("ejemplares_prestados"));
        libro.setActivo(rs.getBoolean("activo"));
        return libro;
    }
}
