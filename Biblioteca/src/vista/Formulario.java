package vista;

import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class Formulario extends Dialog<Boolean> {
    @FunctionalInterface
    public interface Guardar {
        void ejecutar();
    }

    private final GridPane campos = new GridPane();
    private final Label error = new Label();
    private int fila;

    public Formulario(Window duenio, String titulo, String encabezado, Guardar guardar) {
        if (duenio != null) {
            initOwner(duenio);
        }
        setTitle(titulo);
        setHeaderText(encabezado);
        getDialogPane().getStylesheets().add(AppBiblioteca.hojaEstilos());

        campos.setHgap(10);
        campos.setVgap(8);
        error.getStyleClass().add("error-formulario");
        error.setWrapText(true);
        error.setMaxWidth(440);
        error.setManaged(false);
        error.setVisible(false);
        getDialogPane().setContent(new VBox(12, campos, error));

        ButtonType aceptar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(aceptar, cancelar);
        Button botonAceptar = (Button) getDialogPane().lookupButton(aceptar);
        botonAceptar.getStyleClass().add("boton-principal");
        botonAceptar.addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                guardar.ejecutar();
            } catch (RuntimeException e) {
                error.setText(Dialogos.mensajeDe(e));
                error.setManaged(true);
                error.setVisible(true);
                getDialogPane().getScene().getWindow().sizeToScene();
                evento.consume();
            }
        });
        setResultConverter(b -> b == aceptar);
    }

    public void agregar(String etiqueta, Node campo) {
        campos.add(new Label(etiqueta), 0, fila);
        GridPane.setHgrow(campo, Priority.ALWAYS);
        if (campo instanceof javafx.scene.control.Control c) {
            c.setPrefWidth(320);
        }
        campos.add(campo, 1, fila);
        fila++;
    }

    public boolean mostrar() {
        return showAndWait().orElse(false);
    }
}
