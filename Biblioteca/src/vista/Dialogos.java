package vista;

import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.util.Optional;
import java.util.function.Supplier;

public final class Dialogos {
    private static Window ventana;

    private Dialogos() {
    }

    public static void setVentana(Window ventanaPrincipal) {
        ventana = ventanaPrincipal;
    }

    public static boolean ejecutar(Runnable accion) {
        try {
            accion.run();
            return true;
        } catch (RuntimeException e) {
            mostrarError(e);
            return false;
        }
    }

    public static <T> Optional<T> ejecutar(Supplier<T> accion) {
        try {
            return Optional.ofNullable(accion.get());
        } catch (RuntimeException e) {
            mostrarError(e);
            return Optional.empty();
        }
    }

    public static void mostrarError(RuntimeException e) {
        Alert.AlertType tipo;
        String titulo;
        if (e instanceof DatoInvalidoException) {
            tipo = Alert.AlertType.WARNING;
            titulo = "Dato incorrecto";
        } else if (e instanceof ReglaNegocioException) {
            tipo = Alert.AlertType.WARNING;
            titulo = "Operación no permitida";
        } else if (e instanceof ElementoNoEncontradoException) {
            tipo = Alert.AlertType.INFORMATION;
            titulo = "No encontrado";
        } else if (e instanceof AccesoDatosException) {
            tipo = Alert.AlertType.ERROR;
            titulo = "Problema con la base de datos";
        } else {
            tipo = Alert.AlertType.ERROR;
            titulo = "Error inesperado";
            e.printStackTrace();
        }
        mostrar(tipo, titulo, mensajeDe(e));
    }

    public static String mensajeDe(RuntimeException e) {
        boolean propia = e instanceof DatoInvalidoException || e instanceof ReglaNegocioException
                || e instanceof ElementoNoEncontradoException || e instanceof AccesoDatosException;
        if (propia && e.getMessage() != null) {
            return e.getMessage();
        }
        return "Ocurrió un error que no se esperaba (" + e.getClass().getSimpleName()
                + "). Si se repite, avise al equipo de soporte.";
    }

    public static void informar(String titulo, String mensaje) {
        mostrar(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    public static boolean confirmar(String titulo, String mensaje) {
        ButtonType si = new ButtonType("Sí", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("No", ButtonBar.ButtonData.NO);
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, "", si, no);
        preparar(alerta, "Confirmar", titulo, mensaje);
        return alerta.showAndWait().filter(b -> b == si).isPresent();
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, "", new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE));
        preparar(alerta, titulo, titulo, mensaje);
        alerta.showAndWait();
    }

    private static void preparar(Alert alerta, String tituloVentana, String encabezado, String mensaje) {
        alerta.setTitle(tituloVentana);
        alerta.setHeaderText(encabezado);
        Label texto = new Label(mensaje);
        texto.setWrapText(true);
        texto.setMaxWidth(460);
        alerta.getDialogPane().setContent(texto);
        alerta.getDialogPane().getStylesheets().add(AppBiblioteca.hojaEstilos());
        if (ventana != null && ventana.isShowing()) {
            alerta.initOwner(ventana);
        }
    }
}
