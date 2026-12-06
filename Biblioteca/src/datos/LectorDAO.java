package datos;

import modelo.EstadoLector;
import modelo.Lector;

import java.util.List;
import java.util.Optional;

public interface LectorDAO {
    List<Lector> listar();

    Optional<Lector> buscar(String carneBib);

    Optional<Lector> buscarPorCarneIdentidad(String carneId);

    void insertar(Lector lector);

    void actualizar(Lector lector);

    void cambiarEstado(String carneBib, EstadoLector estado);
}
