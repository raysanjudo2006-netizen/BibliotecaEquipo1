package vista;

import datos.ConexionBD;
import datos.InstaladorBD;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

public class ConfigurarConexionVista {
    private final Stage ventana = new Stage();
    private final TextField servidor = new TextField();
    private final TextField puerto = new TextField();
    private final TextField base = new TextField();
    private final TextField usuario = new TextField();
    private final PasswordField contrasena = new PasswordField();
    private final ProgressBar progreso = new ProgressBar();
    private final Label estado = new Label();
    private final Button probar = new Button("Probar conexión");
    private final Button crear = new Button("Crear la base y cargar los datos de ejemplo");
    private final Button guardar = new Button("Guardar y entrar");
    private final Button salir = new Button("Salir");
    private ConexionBD resultado;
    private boolean ocupado;

    public ConfigurarConexionVista(String motivo, InstaladorBD datos) {
        servidor.setText(datos.getServidor());
        puerto.setText(String.valueOf(datos.getPuerto()));
        base.setText(datos.getBase());
        usuario.setText(datos.getUsuario());
        contrasena.setText(datos.getContrasena());

        Label titulo = new Label("Conexión con PostgreSQL");
        titulo.getStyleClass().add("titulo-seccion");
        Label aviso = new Label("No se pudo entrar a la base de datos.\n" + motivo);
        aviso.getStyleClass().add("aviso-conexion");
        aviso.setWrapText(true);
        aviso.setMaxWidth(Double.MAX_VALUE);
        Label ayuda = new Label("Escriba los datos de su servidor PostgreSQL. Si la base todavía no existe en esta "
                + "computadora, pulse «Crear la base y cargar los datos de ejemplo».");
        ayuda.getStyleClass().add("ayuda");
        ayuda.setWrapText(true);

        GridPane campos = new GridPane();
        campos.setHgap(10);
        campos.setVgap(8);
        ColumnConstraints etiquetas = new ColumnConstraints();
        etiquetas.setMinWidth(110);
        ColumnConstraints valores = new ColumnConstraints();
        valores.setHgrow(Priority.ALWAYS);
        campos.getColumnConstraints().addAll(etiquetas, valores);
        agregar(campos, 0, "Servidor", servidor);
        agregar(campos, 1, "Puerto", puerto);
        agregar(campos, 2, "Base de datos", base);
        agregar(campos, 3, "Usuario", usuario);
        agregar(campos, 4, "Contraseña", contrasena);

        progreso.setMaxWidth(Double.MAX_VALUE);
        progreso.setVisible(false);
        progreso.setManaged(false);
        estado.setWrapText(true);
        estado.setMaxWidth(Double.MAX_VALUE);

        Label nota = new Label("Al pulsar «Guardar y entrar», estos datos, incluida la contraseña, se guardan en "
                + ConexionBD.ARCHIVO_USUARIO + " para no volver a pedirlos en esta computadora.");
        nota.getStyleClass().add("ayuda");
        nota.setWrapText(true);

        guardar.getStyleClass().add("boton-principal");
        guardar.setDefaultButton(true);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox acciones = new HBox(8, probar, crear);
        HBox finales = new HBox(8, espacio, salir, guardar);

        VBox raiz = new VBox(12, titulo, aviso, ayuda, campos, acciones, progreso, estado, nota, finales);
        raiz.setPadding(new Insets(20));
        raiz.setStyle("-fx-background-color: white;");

        probar.setOnAction(e -> probar());
        crear.setOnAction(e -> crear());
        guardar.setOnAction(e -> guardar());
        salir.setOnAction(e -> ventana.close());

        Scene escena = new Scene(raiz, 640, Region.USE_COMPUTED_SIZE);
        escena.getStylesheets().add(AppBiblioteca.hojaEstilos());
        ventana.setTitle("Biblioteca Municipal — Conexión con la base de datos");
        ventana.initModality(Modality.APPLICATION_MODAL);
        ventana.setScene(escena);
        ventana.setOnCloseRequest(e -> {
            if (ocupado) {
                e.consume();
            }
        });
        contrasena.requestFocus();
    }

    private static void agregar(GridPane campos, int fila, String etiqueta, Node campo) {
        campos.add(new Label(etiqueta), 0, fila);
        campos.add(campo, 1, fila);
    }

    public Optional<ConexionBD> mostrar() {
        ventana.showAndWait();
        return Optional.ofNullable(resultado);
    }

    private Optional<InstaladorBD> leerCampos() {
        try {
            return Optional.of(new InstaladorBD(servidor.getText(), puerto.getText(), base.getText(),
                    usuario.getText(), contrasena.getText()));
        } catch (RuntimeException e) {
            mostrarEstado(Dialogos.mensajeDe(e), false);
            return Optional.empty();
        }
    }

    private void probar() {
        leerCampos().ifPresent(datos -> ejecutar("Probando la conexión…", trabajo -> {
            datos.verificar();
            return "Conexión correcta: la base «" + datos.getBase() + "» tiene todas las tablas del sistema.";
        }, null));
    }

    private void crear() {
        leerCampos().ifPresent(datos -> {
            boolean seguir = Dialogos.confirmar("Crear la base de datos",
                    "Se creará la base «" + datos.getBase() + "» si no existe y se cargarán las tablas y los datos "
                            + "de ejemplo.\n\nSi esa base ya tenía las tablas del sistema, se borran y se vuelven a "
                            + "crear con los datos de ejemplo. ¿Desea continuar?");
            if (!seguir) {
                return;
            }
            ejecutar("Creando la base de datos…", trabajo -> {
                trabajo.avanzar("Creando la base «" + datos.getBase() + "»…", 0);
                boolean creada = datos.crearBase();
                int[] paso = {1};
                datos.cargarScripts(script -> trabajo.avanzar("Ejecutando " + script + "…", paso[0]++));
                trabajo.avanzar("Comprobando las tablas…", 3);
                datos.verificar();
                String inicio = creada ? "Se creó la base «" + datos.getBase() + "»"
                        : "La base «" + datos.getBase() + "» ya existía";
                return inicio + " y se cargaron las tablas y los datos de ejemplo. Ya puede pulsar «Guardar y entrar».";
            }, null);
        });
    }

    private void guardar() {
        leerCampos().ifPresent(datos -> ejecutar("Comprobando la conexión…", trabajo -> {
            datos.verificar();
            Path archivo = datos.guardar(ConexionBD.ARCHIVO_USUARIO);
            if (Files.isRegularFile(ConexionBD.ARCHIVO_LOCAL)) {
                datos.guardar(ConexionBD.ARCHIVO_LOCAL);
            }
            return "Configuración guardada en " + archivo + ".";
        }, mensaje -> {
            resultado = datos.conexion();
            ventana.close();
        }));
    }

    private void ejecutar(String inicio, Paso paso, Consumer<String> alTerminar) {
        Trabajo trabajo = new Trabajo(paso);
        ocupar(true);
        estado.getStyleClass().removeAll("error-formulario", "estado-correcto");
        estado.setText(inicio);
        progreso.progressProperty().bind(trabajo.progressProperty());
        trabajo.messageProperty().addListener((obs, antes, ahora) -> {
            if (ahora != null && !ahora.isEmpty()) {
                estado.setText(ahora);
            }
        });
        trabajo.setOnSucceeded(e -> {
            ocupar(false);
            mostrarEstado(trabajo.getValue(), true);
            if (alTerminar != null) {
                alTerminar.accept(trabajo.getValue());
            }
        });
        trabajo.setOnFailed(e -> {
            ocupar(false);
            Throwable causa = trabajo.getException();
            String mensaje = causa instanceof RuntimeException r ? Dialogos.mensajeDe(r)
                    : "No se pudo terminar la operación (" + causa.getMessage() + ").";
            mostrarEstado(mensaje, false);
        });
        Thread hilo = new Thread(trabajo, "biblioteca-instalador");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void ocupar(boolean valor) {
        ocupado = valor;
        for (Node n : new Node[]{servidor, puerto, base, usuario, contrasena, probar, crear, guardar, salir}) {
            n.setDisable(valor);
        }
        progreso.setVisible(valor);
        progreso.setManaged(valor);
        if (!valor) {
            progreso.progressProperty().unbind();
        }
        ventana.sizeToScene();
    }

    private void mostrarEstado(String texto, boolean correcto) {
        estado.getStyleClass().removeAll("error-formulario", "estado-correcto");
        estado.getStyleClass().add(correcto ? "estado-correcto" : "error-formulario");
        estado.setText(texto);
        ventana.sizeToScene();
    }

    @FunctionalInterface
    private interface Paso {
        String ejecutar(Trabajo trabajo) throws Exception;
    }

    private static final class Trabajo extends Task<String> {
        private static final double PASOS = 3;
        private final Paso paso;

        private Trabajo(Paso paso) {
            this.paso = paso;
        }

        @Override
        protected String call() throws Exception {
            return paso.ejecutar(this);
        }

        private void avanzar(String mensaje, double hecho) {
            updateMessage(mensaje);
            updateProgress(hecho, PASOS);
        }
    }
}
