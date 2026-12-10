package vista;

import modelo.EstadoLector;
import modelo.Lector;
import modelo.Prestamo;
import modelo.Validar;
import servicio.BibliotecaServicio;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

public class LectoresPestana extends Tab {
    private static final PseudoClass SUSPENDIDO = PseudoClass.getPseudoClass("suspendido");

    private final BibliotecaServicio servicio;
    private final Consumer<String> estado;
    private final ObservableList<Lector> lectores = FXCollections.observableArrayList();
    private final FilteredList<Lector> filtrados = new FilteredList<>(lectores);
    private final TableView<Lector> tabla = new TableView<>();
    private final TextField buscador = new TextField();
    private final Label contador = new Label();

    public LectoresPestana(BibliotecaServicio servicio, Consumer<String> estado) {
        super("Lectores");
        this.servicio = servicio;
        this.estado = estado;
        setClosable(false);

        buscador.setPromptText("Buscar por carné, carné de identidad, nombre, apellidos o dirección…");
        buscador.textProperty().addListener((o, a, b) -> filtrar());
        HBox.setHgrow(buscador, Priority.ALWAYS);

        Button nuevo = new Button("Inscribir lector");
        nuevo.getStyleClass().add("boton-principal");
        nuevo.setOnAction(e -> abrirFormulario(null));
        Button modificar = new Button("Modificar");
        modificar.setOnAction(e -> seleccionado().ifPresent(this::abrirFormulario));
        Button suspender = new Button("Suspender");
        suspender.getStyleClass().add("boton-peligro");
        suspender.setOnAction(e -> seleccionado().ifPresent(this::suspender));
        Button reactivar = new Button("Reactivar");
        reactivar.setOnAction(e -> seleccionado().ifPresent(this::reactivar));
        Button historial = new Button("Ver historial");
        historial.setOnAction(e -> seleccionado().ifPresent(this::verHistorial));
        Button actualizar = new Button("Actualizar");
        actualizar.setOnAction(e -> recargar());

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(8, buscador, espacio, nuevo, modificar, suspender, reactivar, historial, actualizar);
        barra.setAlignment(Pos.CENTER_LEFT);

        armarTabla();
        contador.getStyleClass().add("ayuda");
        VBox contenido = new VBox(10, barra, tabla, contador);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        contenido.getStyleClass().add("contenido-pestana");
        setContent(contenido);

        setOnSelectionChanged(e -> {
            if (isSelected()) {
                recargar();
            }
        });
        recargar();
    }

    private void armarTabla() {
        tabla.getColumns().add(Tablas.columna("Carné", Lector::getCarneBib, 75));
        tabla.getColumns().add(Tablas.columna("Carné de identidad", Lector::getCarneId, 120));
        tabla.getColumns().add(Tablas.columna("Nombre", Lector::getNombre, 100));
        tabla.getColumns().add(Tablas.columna("Apellidos", Lector::getApellidos, 150));
        tabla.getColumns().add(Tablas.columna("Dirección", Lector::getDireccion, 250));
        tabla.getColumns().add(Tablas.columna("Teléfono", l -> l.getTelefono() == null ? "—" : l.getTelefono(), 85));
        tabla.getColumns().add(Tablas.columna("Inscripción", l -> Formato.fecha(l.getFechaInscripcion()), 90));
        tabla.getColumns().add(Tablas.columna("Estado", l -> l.getEstado().getEtiqueta(), 85));
        tabla.getColumns().add(Tablas.columnaNumero("Préstamos activos",
                l -> servicio.getLista().contarPorLector(l.getCarneBib()), 115));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        SortedList<Lector> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);
        tabla.setRowFactory(t -> {
            TableRow<Lector> fila = new TableRow<>() {
                @Override
                protected void updateItem(Lector l, boolean vacio) {
                    super.updateItem(l, vacio);
                    pseudoClassStateChanged(SUSPENDIDO, !vacio && l != null && !l.estaActivo());
                }
            };
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) {
                    abrirFormulario(fila.getItem());
                }
            });
            return fila;
        });
        Tablas.sinFilas(tabla, "No hay lectores que coincidan con la búsqueda.");
    }

    private Optional<Lector> seleccionado() {
        Lector l = tabla.getSelectionModel().getSelectedItem();
        if (l == null) {
            Dialogos.informar("Seleccione un lector", "Primero haga clic sobre un lector de la tabla.");
        }
        return Optional.ofNullable(l);
    }

    public void recargar() {
        Dialogos.ejecutar(() -> {
            Lector sel = tabla.getSelectionModel().getSelectedItem();
            lectores.setAll(servicio.listarLectores());
            filtrar();
            if (sel != null) {
                tabla.getItems().stream().filter(l -> l.getCarneBib().equals(sel.getCarneBib())).findFirst()
                        .ifPresent(l -> tabla.getSelectionModel().select(l));
            }
        });
    }

    private void filtrar() {
        String texto = buscador.getText() == null ? "" : buscador.getText().trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(l -> texto.isEmpty()
                || (l.getCarneBib() + " " + l.getCarneId() + " " + l.getNombreCompleto() + " " + l.getDireccion())
                .toLowerCase(Locale.ROOT).contains(texto));
        long suspendidos = lectores.stream().filter(l -> l.getEstado() == EstadoLector.SUSPENDIDO).count();
        contador.setText("Mostrando " + filtrados.size() + " de " + lectores.size() + " lectores ("
                + suspendidos + " suspendido(s)).");
    }

    private void abrirFormulario(Lector existente) {
        boolean nuevo = existente == null;
        TextField carne = new TextField(nuevo ? "" : existente.getCarneBib());
        carne.setPromptText("L-0045");
        carne.setDisable(!nuevo);
        TextField carneId = new TextField(nuevo ? "" : existente.getCarneId());
        carneId.setPromptText("11 dígitos");
        TextField nombre = new TextField(nuevo ? "" : existente.getNombre());
        TextField apellidos = new TextField(nuevo ? "" : existente.getApellidos());
        TextField direccion = new TextField(nuevo ? "" : existente.getDireccion());
        TextField telefono = new TextField(nuevo || existente.getTelefono() == null ? "" : existente.getTelefono());
        telefono.setPromptText("8 dígitos (opcional)");
        DatePicker inscripcion = Formato.selectorFecha(nuevo ? servicio.hoy() : existente.getFechaInscripcion());

        Formulario f = new Formulario(getTabPane().getScene().getWindow(),
                nuevo ? "Inscribir lector" : "Modificar lector",
                nuevo ? "Datos del lector que se inscribe" : "Lector " + existente.getCarneBib()
                        + " — estado: " + existente.getEstado().getEtiqueta(),
                () -> {
                    LocalDate fechaInscripcion = Formato.valor(inscripcion);
                    if (fechaInscripcion != null && fechaInscripcion.isAfter(servicio.hoy())) {
                        throw new excepciones.DatoInvalidoException(
                                "La fecha de inscripción no puede ser posterior a hoy.");
                    }
                    Lector lector = new Lector(carne.getText(), carneId.getText(), nombre.getText(),
                            apellidos.getText(), direccion.getText(), telefono.getText(), fechaInscripcion,
                            nuevo ? EstadoLector.ACTIVO : existente.getEstado());
                    if (nuevo) {
                        servicio.registrarLector(lector);
                    } else {
                        servicio.modificarLector(lector);
                    }
                });
        f.agregar("Carné de la biblioteca:", carne);
        f.agregar("Carné de identidad:", carneId);
        f.agregar("Nombre:", nombre);
        f.agregar("Apellidos:", apellidos);
        f.agregar("Dirección:", direccion);
        f.agregar("Teléfono:", telefono);
        f.agregar("Fecha de inscripción:", inscripcion);
        if (f.mostrar()) {
            recargar();
            estado.accept(nuevo ? "Lector " + Validar.normalizarClave(carne.getText()) + " inscrito."
                    : "Lector " + existente.getCarneBib() + " modificado.");
        }
    }

    private void suspender(Lector lector) {
        if (!Dialogos.confirmar("¿Suspender a " + lector.getNombreCompleto() + "?",
                "El lector " + lector.getCarneBib() + " no podrá recibir préstamos hasta que se reactive.")) {
            return;
        }
        if (Dialogos.ejecutar(() -> servicio.suspenderLector(lector.getCarneBib()))) {
            recargar();
            estado.accept("Lector " + lector.getCarneBib() + " suspendido.");
        }
    }

    private void reactivar(Lector lector) {
        if (Dialogos.ejecutar(() -> servicio.reactivarLector(lector.getCarneBib()))) {
            recargar();
            estado.accept("Lector " + lector.getCarneBib() + " reactivado: ya puede recibir préstamos.");
        }
    }

    private void verHistorial(Lector lector) {
        Optional<List<Prestamo>> historial = Dialogos.ejecutar(() -> servicio.historialDeLector(lector.getCarneBib()));
        if (historial.isEmpty()) {
            return;
        }
        TableView<Prestamo> t = new TableView<>(FXCollections.observableArrayList(historial.get()));
        t.getColumns().add(Tablas.columnaNumero("N.º", Prestamo::getNumero, 55));
        t.getColumns().add(Tablas.columna("Código", Prestamo::getCodigoLibro, 75));
        t.getColumns().add(Tablas.columna("Título", Prestamo::getTituloLibro, 220));
        t.getColumns().add(Tablas.columna("Préstamo", p -> Formato.fecha(p.getFechaPrestamo()), 90));
        t.getColumns().add(Tablas.columna("Vence", p -> Formato.fecha(p.getFechaPrevistaDevolucion()), 90));
        t.getColumns().add(Tablas.columna("Devuelto", p -> Formato.fecha(p.getFechaRealDevolucion()), 90));
        t.getColumns().add(Tablas.columna("Estado", p -> p.getEstado(servicio.hoy()).getEtiqueta(), 80));
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Tablas.sinFilas(t, "Este lector todavía no ha tenido préstamos.");
        t.setPrefSize(760, 320);

        Dialog<Void> d = new Dialog<>();
        d.initOwner(getTabPane().getScene().getWindow());
        d.setTitle("Historial de préstamos");
        d.setHeaderText(lector.getNombreCompleto() + " (" + lector.getCarneBib() + ") — "
                + historial.get().size() + " préstamo(s)");
        d.getDialogPane().getStylesheets().add(AppBiblioteca.hojaEstilos());
        d.getDialogPane().setContent(t);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        d.showAndWait();
    }
}
