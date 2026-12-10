package vista;

import excepciones.DatoInvalidoException;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.WeakHashMap;

public final class Formato {
    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Texto que la persona escribió y no se pudo convertir en fecha, por selector.
    private static final Map<DatePicker, String> TEXTO_NO_VALIDO = new WeakHashMap<>();

    private Formato() {
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "—" : FECHA.format(fecha);
    }

    public static DatePicker selectorFecha(LocalDate inicial) {
        DatePicker selector = new DatePicker(inicial);
        selector.setPromptText("dd/mm/aaaa");
        selector.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return fecha == null ? "" : FECHA.format(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) {
                    TEXTO_NO_VALIDO.remove(selector);
                    return null;
                }
                try {
                    LocalDate fecha = LocalDate.parse(texto.trim(), FECHA);
                    TEXTO_NO_VALIDO.remove(selector);
                    return fecha;
                } catch (DateTimeParseException e) {
                    TEXTO_NO_VALIDO.put(selector, texto.trim());
                    return selector.getValue();
                }
            }
        });
        return selector;
    }

    /**
     * Devuelve la fecha del selector. Si lo último que escribió la persona no era una fecha válida,
     * lanza DatoInvalidoException en vez de usar en silencio la fecha anterior. Un campo vacío devuelve null.
     */
    public static LocalDate valor(DatePicker selector) {
        String noValido = TEXTO_NO_VALIDO.get(selector);
        if (noValido != null) {
            throw new DatoInvalidoException("La fecha «" + noValido
                    + "» no es válida. Escríbala como dd/mm/aaaa (por ejemplo, 18/11/2026).");
        }
        return selector.getValue();
    }
}
