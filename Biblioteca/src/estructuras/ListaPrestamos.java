package estructuras;

import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import modelo.Prestamo;
import modelo.Validar;

import java.time.LocalDate;

public class ListaPrestamos {
    private NodoPrestamo cabeza;
    private int tamano;

    public ListaPrestamos() {
        this.cabeza = null;
        this.tamano = 0;
    }

    public void insertarFinal(Prestamo prestamo) {
        if (prestamo == null) {
            throw new DatoInvalidoException("No se puede insertar un préstamo vacío (nulo) en la lista.");
        }
        NodoPrestamo nuevo = new NodoPrestamo(prestamo);
        if (cabeza == null) {
            cabeza = nuevo;
        } else {
            NodoPrestamo actual = cabeza;
            while (true) {
                if (actual.getDato().getNumero() == prestamo.getNumero()) {
                    throw new DatoInvalidoException("El préstamo número " + prestamo.getNumero()
                            + " ya está en la lista de préstamos activos.");
                }
                if (actual.getSiguiente() == null) {
                    break;
                }
                actual = actual.getSiguiente();
            }
            actual.setSiguiente(nuevo);
        }
        tamano++;
    }

    public Prestamo eliminar(int numero) {
        if (numero <= 0) {
            throw new DatoInvalidoException("El número de préstamo debe ser un entero positivo (por ejemplo, 318).");
        }
        if (cabeza == null) {
            throw new ElementoNoEncontradoException("La lista de préstamos activos está vacía: no hay nada que eliminar.");
        }
        if (cabeza.getDato().getNumero() == numero) {
            Prestamo eliminado = cabeza.getDato();
            cabeza = cabeza.getSiguiente();
            tamano--;
            return eliminado;
        }
        NodoPrestamo anterior = cabeza;
        NodoPrestamo actual = cabeza.getSiguiente();
        while (actual != null) {
            if (actual.getDato().getNumero() == numero) {
                anterior.setSiguiente(actual.getSiguiente());
                tamano--;
                return actual.getDato();
            }
            anterior = actual;
            actual = actual.getSiguiente();
        }
        throw new ElementoNoEncontradoException("No hay ningún préstamo activo con el número " + numero + ".");
    }

    public Prestamo buscar(int numero) {
        NodoPrestamo nodo = buscarNodo(numero);
        if (nodo == null) {
            throw new ElementoNoEncontradoException("No hay ningún préstamo activo con el número " + numero + ".");
        }
        return nodo.getDato();
    }

    public boolean contiene(int numero) {
        return buscarNodo(numero) != null;
    }

    private NodoPrestamo buscarNodo(int numero) {
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            if (actual.getDato().getNumero() == numero) {
                return actual;
            }
            actual = actual.getSiguiente();
        }
        return null;
    }

    public ListaPrestamos buscarPorLector(String carneBib) {
        String carne = Validar.carneBiblioteca(carneBib);
        ListaPrestamos resultado = new ListaPrestamos();
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            if (actual.getDato().getCarneBib().equals(carne)) {
                resultado.anexarSinVerificar(actual.getDato());
            }
            actual = actual.getSiguiente();
        }
        return resultado;
    }

    public int contarPorLector(String carneBib) {
        String carne = Validar.carneBiblioteca(carneBib);
        int cantidad = 0;
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            if (actual.getDato().getCarneBib().equals(carne)) {
                cantidad++;
            }
            actual = actual.getSiguiente();
        }
        return cantidad;
    }

    public ListaPrestamos obtenerAtrasados(LocalDate fecha) {
        Validar.noNulo(fecha, "la fecha para buscar los atrasados");
        ListaPrestamos resultado = new ListaPrestamos();
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            if (actual.getDato().estaAtrasado(fecha)) {
                resultado.anexarSinVerificar(actual.getDato());
            }
            actual = actual.getSiguiente();
        }
        return resultado;
    }

    private void anexarSinVerificar(Prestamo prestamo) {
        NodoPrestamo nuevo = new NodoPrestamo(prestamo);
        if (cabeza == null) {
            cabeza = nuevo;
        } else {
            NodoPrestamo ultimo = cabeza;
            while (ultimo.getSiguiente() != null) {
                ultimo = ultimo.getSiguiente();
            }
            ultimo.setSiguiente(nuevo);
        }
        tamano++;
    }

    public int tamano() {
        return tamano;
    }

    public boolean estaVacia() {
        return cabeza == null;
    }

    public NodoPrestamo getCabeza() {
        return cabeza;
    }

    public void vaciar() {
        cabeza = null;
        tamano = 0;
    }

    public Prestamo[] aArreglo() {
        Prestamo[] arreglo = new Prestamo[tamano];
        int i = 0;
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            arreglo[i++] = actual.getDato();
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        NodoPrestamo actual = cabeza;
        while (actual != null) {
            sb.append(actual.getDato()).append(" -> ");
            actual = actual.getSiguiente();
        }
        return sb.append("null").toString();
    }
}
