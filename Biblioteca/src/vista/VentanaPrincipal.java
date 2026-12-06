package vista;

import modelo.Usuario;
import servicio.BibliotecaServicio;
import servicio.ReporteServicio;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class VentanaPrincipal {
    private final Scene escena;
    private final Label estado = new Label();

    public VentanaPrincipal(Usuario usuario, BibliotecaServicio biblioteca, ReporteServicio reportes,
                            int suspendidosAlIniciar, Runnable cerrarSesion) {
        Label titulo = new Label("Biblioteca Municipal");
        titulo.getStyleClass().add("titulo-app");
        Label subtitulo = new Label("Sistema de préstamos");
        subtitulo.getStyleClass().add("subtitulo-app");
        Label quien = new Label(usuario.getNombreCompleto() + " · " + usuario.getRol().getEtiqueta());
        quien.getStyleClass().add("usuario");
        Button salir = new Button("Cerrar sesión");
        salir.setOnAction(e -> cerrarSesion.run());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(14, new VBox(titulo, subtitulo), espacio, quien, salir);
        barra.getStyleClass().add("barra-superior");
        barra.setAlignment(Pos.CENTER_LEFT);

        TabPane pestanas = new TabPane();
        if (usuario.getRol().puedeOperar()) {
            pestanas.getTabs().add(new LibrosPestana(biblioteca, this::avisar));
            pestanas.getTabs().add(new LectoresPestana(biblioteca, this::avisar));
            PrestamosPestana prestamos = new PrestamosPestana(biblioteca, this::avisar);
            pestanas.getTabs().add(prestamos);
            pestanas.getTabs().add(new ReportesPestana(reportes));
            pestanas.getSelectionModel().select(prestamos);
            prestamos.setOnSelectionChanged(e -> {
                if (prestamos.isSelected()) {
                    prestamos.refrescar();
                }
            });
        } else {
            pestanas.getTabs().add(new ReportesPestana(reportes));
        }

        HBox pie = new HBox(estado);
        pie.getStyleClass().add("barra-estado");
        avisar("Bienvenida, " + usuario.getNombreCompleto() + ". Hoy es " + Formato.fecha(biblioteca.hoy())
                + ". Préstamos activos: " + biblioteca.totalPrestamosActivos()
                + (suspendidosAlIniciar > 0
                ? ". Se suspendió automáticamente a " + suspendidosAlIniciar + " lector(es) por atrasos de más de 30 días."
                : "."));

        BorderPane raiz = new BorderPane(pestanas);
        raiz.setTop(barra);
        raiz.setBottom(pie);
        escena = new Scene(raiz, 1320, 800);
        escena.getStylesheets().add(AppBiblioteca.hojaEstilos());
    }

    private void avisar(String mensaje) {
        estado.setText(mensaje);
    }

    public Scene getEscena() {
        return escena;
    }
}
