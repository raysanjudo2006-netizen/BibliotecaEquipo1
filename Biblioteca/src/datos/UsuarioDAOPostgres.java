package datos;

import modelo.Rol;
import modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

public class UsuarioDAOPostgres implements UsuarioDAO {
    private final ConexionBD conexion;

    public UsuarioDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public Optional<Usuario> buscarPorNombre(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT id_usuario, nombre_usuario, hash_contrasena, sal, rol, nombre_completo "
                + "FROM usuario WHERE nombre_usuario = ?";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario.trim().toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Usuario(
                        rs.getInt("id_usuario"),
                        rs.getString("nombre_usuario"),
                        rs.getString("hash_contrasena"),
                        rs.getString("sal"),
                        Rol.desdeTexto(rs.getString("rol")),
                        rs.getString("nombre_completo")));
            }
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "buscar el usuario");
        }
    }
}
