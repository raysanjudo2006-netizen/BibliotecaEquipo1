package modelo;

import excepciones.DatoInvalidoException;

public enum EstadoLector {
    ACTIVO("activo", "Activo"),
    SUSPENDIDO("suspendido", "Suspendido");

    private final String valorBD;
    private final String etiqueta;

    EstadoLector(String valorBD, String etiqueta) {
        this.valorBD = valorBD;
        this.etiqueta = etiqueta;
    }

    public String getValorBD() {
        return valorBD;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoLector desdeTexto(String texto) {
        if (texto != null) {
            for (EstadoLector e : values()) {
                if (e.valorBD.equalsIgnoreCase(texto.trim())) {
                    return e;
                }
            }
        }
        throw new DatoInvalidoException("El estado del lector «" + texto
                + "» no existe. Use: activo o suspendido.");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
