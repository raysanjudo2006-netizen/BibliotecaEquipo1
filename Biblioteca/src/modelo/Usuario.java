package modelo;

import excepciones.DatoInvalidoException;

public class Usuario {
    private final int id;
    private final String nombreUsuario;
    private final String hashContrasena;
    private final String sal;
    private final Rol rol;
    private final String nombreCompleto;

    public Usuario(int id, String nombreUsuario, String hashContrasena, String sal,
                   Rol rol, String nombreCompleto) {
        this.id = id;
        this.nombreUsuario = Validar.nombreUsuario(nombreUsuario);
        if (hashContrasena == null || !Validar.FORMATO_HASH.matcher(hashContrasena).matches()) {
            throw new DatoInvalidoException(
                    "El resumen de la contraseña debe tener 64 caracteres hexadecimales en minúscula.");
        }
        this.hashContrasena = hashContrasena;
        this.sal = Validar.texto(sal, "la sal", 64);
        this.rol = Validar.noNulo(rol, "el rol");
        this.nombreCompleto = Validar.texto(nombreCompleto, "el nombre completo", 100);
    }

    public int getId() {
        return id;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getHashContrasena() {
        return hashContrasena;
    }

    public String getSal() {
        return sal;
    }

    public Rol getRol() {
        return rol;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    @Override
    public String toString() {
        return nombreCompleto + " (" + rol + ")";
    }
}
