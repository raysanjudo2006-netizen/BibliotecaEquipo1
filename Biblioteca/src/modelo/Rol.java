package modelo;

import excepciones.DatoInvalidoException;

public enum Rol {
    BIBLIOTECARIA("bibliotecaria", "Bibliotecaria"),
    DIRECTORA("directora", "Directora");

    private final String valorBD;
    private final String etiqueta;

    Rol(String valorBD, String etiqueta) {
        this.valorBD = valorBD;
        this.etiqueta = etiqueta;
    }

    public String getValorBD() {
        return valorBD;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean puedeOperar() {
        return this == BIBLIOTECARIA;
    }

    public static Rol desdeTexto(String texto) {
        if (texto != null) {
            for (Rol r : values()) {
                if (r.valorBD.equalsIgnoreCase(texto.trim())) {
                    return r;
                }
            }
        }
        throw new DatoInvalidoException("El rol «" + texto
                + "» no existe. Use: bibliotecaria o directora.");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
