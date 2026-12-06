package modelo;

import excepciones.DatoInvalidoException;

public enum Categoria {
    LITERATURA("literatura", "Literatura"),
    CIENCIA("ciencia", "Ciencia"),
    HISTORIA("historia", "Historia"),
    INFANTIL("infantil", "Infantil"),
    CONSULTA("consulta", "Consulta");

    private final String valorBD;
    private final String etiqueta;

    Categoria(String valorBD, String etiqueta) {
        this.valorBD = valorBD;
        this.etiqueta = etiqueta;
    }

    public String getValorBD() {
        return valorBD;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esConsulta() {
        return this == CONSULTA;
    }

    public static Categoria desdeTexto(String texto) {
        if (texto != null) {
            String limpio = texto.trim();
            for (Categoria c : values()) {
                if (c.valorBD.equalsIgnoreCase(limpio) || c.etiqueta.equalsIgnoreCase(limpio)) {
                    return c;
                }
            }
        }
        throw new DatoInvalidoException("La categoría «" + texto
                + "» no existe. Use: literatura, ciencia, historia, infantil o consulta.");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
