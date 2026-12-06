package vista;

import java.util.Locale;

public final class Lanzador {
    private Lanzador() {
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("es-ES"));
        AppBiblioteca.main(args);
    }
}
