package datos;

import modelo.Usuario;

import java.util.Optional;

public interface UsuarioDAO {
    Optional<Usuario> buscarPorNombre(String nombreUsuario);
}
