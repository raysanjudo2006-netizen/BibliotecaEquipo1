package datos;

import modelo.Libro;

import java.util.List;
import java.util.Optional;

public interface LibroDAO {
    List<Libro> listar();

    Optional<Libro> buscar(String codigo);

    void insertar(Libro libro);

    void actualizar(Libro libro);

    void darDeBaja(String codigo);
}
