package estructuras;

import modelo.Prestamo;

public class NodoPrestamo {
    private final Prestamo dato;
    private NodoPrestamo siguiente;

    public NodoPrestamo(Prestamo dato) {
        this.dato = dato;
        this.siguiente = null;
    }

    public Prestamo getDato() {
        return dato;
    }

    public NodoPrestamo getSiguiente() {
        return siguiente;
    }

    void setSiguiente(NodoPrestamo siguiente) {
        this.siguiente = siguiente;
    }
}
