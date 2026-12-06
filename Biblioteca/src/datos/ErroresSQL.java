package datos;

import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import excepciones.ReglaNegocioException;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import java.sql.SQLException;

public final class ErroresSQL {
    private ErroresSQL() {
    }

    public static RuntimeException traducir(SQLException e, String accion) {
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        String restriccion = restriccion(e);
        switch (estado) {
            case "P0001":
                return new ReglaNegocioException(mensajeServidor(e), e);
            case "23505":
                return new DatoInvalidoException(mensajeRepetido(restriccion), e);
            case "23514":
                return new DatoInvalidoException("No se pudo " + accion
                        + ": algún dato no cumple las reglas de la base de datos (" + restriccion + ").", e);
            case "23503":
                return new ReglaNegocioException(mensajeClaveForanea(restriccion, accion), e);
            default:
                if (estado.startsWith("08")) {
                    return new AccesoDatosException("Se perdió la conexión con la base de datos al "
                            + accion + ". Revise que PostgreSQL esté encendido e intente de nuevo.", e);
                }
                return new AccesoDatosException("Error de la base de datos al " + accion + ": "
                        + mensajeServidor(e), e);
        }
    }

    private static String mensajeRepetido(String restriccion) {
        switch (restriccion) {
            case "pk_libro":
                return "Ya existe un libro con ese código.";
            case "pk_lector":
                return "Ya existe un lector con ese carné de la biblioteca.";
            case "uq_lector_carne_id":
                return "Ya existe un lector con ese carné de identidad.";
            case "uq_usuario_nombre":
                return "Ya existe un usuario con ese nombre.";
            case "pk_prestamo":
                return "Ya existe un préstamo con ese número.";
            default:
                return "Ese dato ya está registrado y no puede repetirse.";
        }
    }

    private static String mensajeClaveForanea(String restriccion, String accion) {
        switch (restriccion) {
            case "fk_prestamo_libro":
                return "No se pudo " + accion + ": el libro no existe o tiene préstamos registrados.";
            case "fk_prestamo_lector":
                return "No se pudo " + accion + ": el lector no existe o tiene préstamos registrados.";
            default:
                return "No se pudo " + accion + " porque hay datos relacionados.";
        }
    }

    static String restriccion(SQLException e) {
        if (e instanceof PSQLException p) {
            ServerErrorMessage m = p.getServerErrorMessage();
            if (m != null && m.getConstraint() != null) {
                return m.getConstraint();
            }
        }
        return "";
    }

    static String mensajeServidor(SQLException e) {
        if (e instanceof PSQLException p) {
            ServerErrorMessage m = p.getServerErrorMessage();
            if (m != null && m.getMessage() != null) {
                return m.getMessage();
            }
        }
        return e.getMessage();
    }
}
