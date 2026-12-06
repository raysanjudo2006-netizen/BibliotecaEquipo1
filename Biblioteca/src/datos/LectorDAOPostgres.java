package datos;

import excepciones.ElementoNoEncontradoException;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Validar;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LectorDAOPostgres implements LectorDAO {
    private static final String SELECT =
            "SELECT carne_bib, carne_id, nombre, apellidos, direccion, telefono, "
            + "fecha_inscripcion, estado FROM lector ";

    private final ConexionBD conexion;

    public LectorDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<Lector> listar() {
        List<Lector> lectores = new ArrayList<>();
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY carne_bib");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lectores.add(leer(rs));
            }
            return lectores;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "leer los lectores");
        }
    }

    @Override
    public Optional<Lector> buscar(String carneBib) {
        return buscarUno(SELECT + "WHERE carne_bib = ?", Validar.normalizarClave(carneBib));
    }

    @Override
    public Optional<Lector> buscarPorCarneIdentidad(String carneId) {
        return buscarUno(SELECT + "WHERE carne_id = ?", Validar.normalizarClave(carneId));
    }

    private Optional<Lector> buscarUno(String sql, String valor) {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "buscar el lector");
        }
    }

    @Override
    public void insertar(Lector lector) {
        String sql = "INSERT INTO lector (carne_bib, carne_id, nombre, apellidos, direccion, telefono, "
                + "fecha_inscripcion, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, lector.getCarneBib());
            ps.setString(2, lector.getCarneId());
            ps.setString(3, lector.getNombre());
            ps.setString(4, lector.getApellidos());
            ps.setString(5, lector.getDireccion());
            ponerTelefono(ps, 6, lector.getTelefono());
            ps.setDate(7, Date.valueOf(lector.getFechaInscripcion()));
            ps.setString(8, lector.getEstado().getValorBD());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "inscribir el lector");
        }
    }

    @Override
    public void actualizar(Lector lector) {
        String sql = "UPDATE lector SET carne_id = ?, nombre = ?, apellidos = ?, direccion = ?, "
                + "telefono = ?, fecha_inscripcion = ?, estado = ? WHERE carne_bib = ?";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, lector.getCarneId());
            ps.setString(2, lector.getNombre());
            ps.setString(3, lector.getApellidos());
            ps.setString(4, lector.getDireccion());
            ponerTelefono(ps, 5, lector.getTelefono());
            ps.setDate(6, Date.valueOf(lector.getFechaInscripcion()));
            ps.setString(7, lector.getEstado().getValorBD());
            ps.setString(8, lector.getCarneBib());
            if (ps.executeUpdate() == 0) {
                throw new ElementoNoEncontradoException("No existe ningún lector con el carné " + lector.getCarneBib() + ".");
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "modificar el lector");
        }
    }

    @Override
    public void cambiarEstado(String carneBib, EstadoLector estado) {
        String carne = Validar.normalizarClave(carneBib);
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE lector SET estado = ? WHERE carne_bib = ?")) {
            ps.setString(1, estado.getValorBD());
            ps.setString(2, carne);
            if (ps.executeUpdate() == 0) {
                throw new ElementoNoEncontradoException("No existe ningún lector con el carné " + carne + ".");
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "cambiar el estado del lector");
        }
    }

    private static void ponerTelefono(PreparedStatement ps, int indice, String telefono) throws SQLException {
        if (telefono == null) {
            ps.setNull(indice, Types.CHAR);
        } else {
            ps.setString(indice, telefono);
        }
    }

    private static Lector leer(ResultSet rs) throws SQLException {
        return new Lector(
                rs.getString("carne_bib"),
                rs.getString("carne_id"),
                rs.getString("nombre"),
                rs.getString("apellidos"),
                rs.getString("direccion"),
                rs.getString("telefono"),
                rs.getDate("fecha_inscripcion").toLocalDate(),
                EstadoLector.desdeTexto(rs.getString("estado")));
    }
}
