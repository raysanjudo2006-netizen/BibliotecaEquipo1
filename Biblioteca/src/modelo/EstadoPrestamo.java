package modelo;

public enum EstadoPrestamo {
    ACTIVO("Activo"),
    ATRASADO("Atrasado"),
    DEVUELTO("Devuelto");

    private final String etiqueta;

    EstadoPrestamo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
