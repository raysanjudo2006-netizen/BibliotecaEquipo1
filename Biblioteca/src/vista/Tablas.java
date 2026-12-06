package vista;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Function;

public final class Tablas {
    private Tablas() {
    }

    public static <T> TableColumn<T, String> columna(String titulo, Function<T, String> valor, double ancho) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new ReadOnlyStringWrapper(valor.apply(d.getValue())));
        c.setPrefWidth(ancho);
        return c;
    }

    public static <T> TableColumn<T, Number> columnaNumero(String titulo, Function<T, Number> valor, double ancho) {
        TableColumn<T, Number> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new javafx.beans.property.ReadOnlyObjectWrapper<>(valor.apply(d.getValue())));
        c.setPrefWidth(ancho);
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        return c;
    }

    public static void sinFilas(TableView<?> tabla, String mensaje) {
        Label l = new Label(mensaje);
        l.getStyleClass().add("ayuda");
        tabla.setPlaceholder(l);
    }
}
