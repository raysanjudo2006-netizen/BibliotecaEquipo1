package vista;

import modelo.Usuario;
import servicio.AutenticacionServicio;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class LoginVista {
    private final Scene escena;

    public LoginVista(AutenticacionServicio autenticacion, Consumer<Usuario> alEntrar) {
        Label titulo = new Label("Biblioteca Municipal");
        titulo.getStyleClass().add("titulo-login");
        Label subtitulo = new Label("Sistema de préstamos");
        subtitulo.getStyleClass().add("ayuda");

        TextField usuario = new TextField();
        usuario.setPromptText("Usuario");
        PasswordField contrasena = new PasswordField();
        contrasena.setPromptText("Contraseña");
        Label error = new Label();
        error.getStyleClass().add("error-formulario");
        error.setWrapText(true);

        Button entrar = new Button("Entrar");
        entrar.getStyleClass().add("boton-principal");
        entrar.setDefaultButton(true);
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setOnAction(e -> {
            error.setText("");
            try {
                Usuario u = autenticacion.iniciarSesion(usuario.getText(), contrasena.getText());
                contrasena.clear();
                alEntrar.accept(u);
            } catch (RuntimeException ex) {
                error.setText(Dialogos.mensajeDe(ex));
                contrasena.clear();
                contrasena.requestFocus();
            }
        });

        VBox tarjeta = new VBox(12, titulo, subtitulo, new Label("Usuario"), usuario,
                new Label("Contraseña"), contrasena, entrar, error);
        tarjeta.getStyleClass().add("tarjeta-login");
        tarjeta.setMaxWidth(360);
        tarjeta.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane fondo = new StackPane(tarjeta);
        fondo.getStyleClass().add("fondo-login");
        StackPane.setAlignment(tarjeta, Pos.CENTER);
        escena = new Scene(fondo, 1000, 640);
        escena.getStylesheets().add(AppBiblioteca.hojaEstilos());
        usuario.requestFocus();
    }

    public Scene getEscena() {
        return escena;
    }
}
