package servicio;

import datos.UsuarioDAO;
import excepciones.DatoInvalidoException;
import modelo.Usuario;

import java.util.Optional;

public class AutenticacionServicio {
    public static final String MENSAJE_INCORRECTO = "Usuario o contraseña incorrectos.";

    private static final String SAL_RELLENO = "00000000000000000000000000000000";
    private static final String HASH_RELLENO = Seguridad.resumen(SAL_RELLENO, "relleno");

    private final UsuarioDAO usuarioDAO;
    private Usuario usuarioActual;

    public AutenticacionServicio(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    public Usuario iniciarSesion(String nombreUsuario, String contrasena) {
        if (nombreUsuario == null || nombreUsuario.isBlank()
                || contrasena == null || contrasena.isEmpty()) {
            throw new DatoInvalidoException("Escriba el usuario y la contraseña.");
        }
        Optional<Usuario> encontrado = usuarioDAO.buscarPorNombre(nombreUsuario);
        if (encontrado.isEmpty()) {
            Seguridad.verificar(contrasena, SAL_RELLENO, HASH_RELLENO);
            throw new DatoInvalidoException(MENSAJE_INCORRECTO);
        }
        Usuario usuario = encontrado.get();
        if (!Seguridad.verificar(contrasena, usuario.getSal(), usuario.getHashContrasena())) {
            throw new DatoInvalidoException(MENSAJE_INCORRECTO);
        }
        usuarioActual = usuario;
        return usuario;
    }

    public void cerrarSesion() {
        usuarioActual = null;
    }

    public Usuario getUsuarioActual() {
        return usuarioActual;
    }
}
