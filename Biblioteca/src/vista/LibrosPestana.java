package vista;

import modelo.Categoria;
import modelo.Libro;
import modelo.Validar;
import servicio.BibliotecaServicio;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Locale;
import java.util.function.Consumer;

public class LibrosPestana extends Tab {
    private static final PseudoClass DE_BAJA = PseudoClass.getPseudoClass("de-baja");

    private final BibliotecaServicio servicio;
    private final Consumer<String> estado;
    private final ObservableList<Libro> libros = FXCollections.observableArrayList();
    private final FilteredList<Libro> filtrados = new FilteredList<>(libros);
    private final TableView<Libro> tabla = new TableView<>();
    private final TextField buscador = new TextField();
    private final CheckBox verBajas = new CheckBox("Mostrar los dados de baja");
    private final Label contador = new Label();

    public LibrosPestana(BibliotecaServicio servicio, Consumer<String> estado) {
        super("Libros");
        this.servicio = servicio;
        this.estado = estado;
        setClosable(false);

        buscador.setPromptText("Buscar por código, título, autor, editorial o categoría…");
        buscador.textProperty().addListener((o, a, b) -> filtrar());
        verBajas.selectedProperty().addListener((o, a, b) -> filtrar());
        HBox.setHgrow(buscador, Priority.ALWAYS);

        Button nuevo = new Button("Nuevo libro");
        nuevo.getStyleClass().add("boton-principal");
        nuevo.setOnAction(e -> abrirFormulario(null));
        Button modificar = new Button("Modificar");
        modificar.setOnAction(e -> seleccionado().ifPresent(this::abrirFormulario));
        Button baja = new Button("Dar de baja");
        baja.getStyleClass().add("boton-peligro");
        baja.setOnAction(e -> seleccionado().ifPresent(this::darDeBaja));
        Button actualizar = new Button("Actualizar");
        actualizar.setOnAction(e -> recargar());

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(8, buscador, verBajas, espacio, nuevo, modificar, baja, actualizar);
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
        tabla.getColumns().add(Tablas.columna("Código", Libro::getCodigo, 80));
        tabla.getColumns().add(Tablas.columna("Título", Libro::getTitulo, 230));
        tabla.getColumns().add(Tablas.columna("Autor", Libro::getAutor, 170));
        tabla.getColumns().add(Tablas.columnaNumero("Año", Libro::getAnioEdicion, 60));
        tabla.getColumns().add(Tablas.columna("Editorial", Libro::getEditorial, 160));
        tabla.getColumns().add(Tablas.columna("Categoría", l -> l.getCategoria().getEtiqueta(), 90));
        tabla.getColumns().add(Tablas.columnaNumero("Ejemplares", Libro::getCantidadEjemplares, 85));
        tabla.getColumns().add(Tablas.columnaNumero("Prestados", Libro::getEjemplaresPrestados, 80));
        tabla.getColumns().add(Tablas.columnaNumero("Disponibles", Libro::getEjemplaresDisponibles, 90));
        tabla.getColumns().add(Tablas.columna("Estado", l -> l.isActivo() ? "En el fondo" : "Dado de baja", 95));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        SortedList<Libro> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);
        tabla.setRowFactory(t -> {
            TableRow<Libro> fila = new TableRow<>() {
                @Override
                protected void updateItem(Libro l, boolean vacio) {
                    super.updateItem(l, vacio);
                    pseudoClassStateChanged(DE_BAJA, !vacio && l != null && !l.isActivo());
                }
            };
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) {
                    abrirFormulario(fila.getItem());
                }
            });
            return fila;
        });
        Tablas.sinFilas(tabla, "No hay libros que coincidan con la búsqueda.");
    }

    private java.util.Optional<Libro> seleccionado() {
        Libro l = tabla.getSelectionModel().getSelectedItem();
        if (l == null) {
            Dialogos.informar("Seleccione un libro", "Primero haga clic sobre un libro de la tabla.");
        }
        return java.util.Optional.ofNullable(l);
    }

    public void recargar() {
        Dialogos.ejecutar(() -> {
            String codigo = tabla.getSelectionModel().getSelectedItem() == null ? null
                    : tabla.getSelectionModel().getSelectedItem().getCodigo();
            libros.setAll(servicio.listarLibros());
            filtrar();
            if (codigo != null) {
                tabla.getItems().stream().filter(l -> l.getCodigo().equals(codigo)).findFirst()
                        .ifPresent(l -> tabla.getSelectionModel().select(l));
            }
        });
    }

    private void filtrar() {
        String texto = buscador.getText() == null ? "" : buscador.getText().trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(l -> (verBajas.isSelected() || l.isActivo())
                && (texto.isEmpty()
                || (l.getCodigo() + " " + l.getTitulo() + " " + l.getAutor() + " " + l.getEditorial() + " "
                + l.getCategoria().getEtiqueta()).toLowerCase(Locale.ROOT).contains(texto)));
        long activos = libros.stream().filter(Libro::isActivo).count();
        contador.setText("Mostrando " + filtrados.size() + " de " + libros.size() + " libros ("
                + activos + " en el fondo, " + (libros.size() - activos) + " dados de baja).");
    }

    private void abrirFormulario(Libro existente) {
        boolean nuevo = existente == null;
        TextField codigo = new TextField(nuevo ? "" : existente.getCodigo());
        codigo.setPromptText("LIT-112");
        codigo.setDisable(!nuevo);
        TextField titulo = new TextField(nuevo ? "" : existente.getTitulo());
        TextField autor = new TextField(nuevo ? "" : existente.getAutor());
        TextField anio = new TextField(nuevo ? "" : String.valueOf(existente.getAnioEdicion()));
        anio.setPromptText("entre " + Libro.ANIO_MINIMO + " y " + Libro.ANIO_MAXIMO);
        TextField editorial = new TextField(nuevo ? "" : existente.getEditorial());
        ComboBox<Categoria> categoria = new ComboBox<>(FXCollections.observableArrayList(Categoria.values()));
        categoria.setValue(nuevo ? null : existente.getCategoria());
        categoria.setPromptText("Elija la categoría");
        TextField cantidad = new TextField(nuevo ? "1" : String.valueOf(existente.getCantidadEjemplares()));

        Formulario f = new Formulario(getTabPane().getScene().getWindow(),
                nuevo ? "Nuevo libro" : "Modificar libro",
                nuevo ? "Datos del libro que se incorpora al fondo"
                        : "Libro " + existente.getCodigo() + (existente.getEjemplaresPrestados() > 0
                        ? " — tiene " + existente.getEjemplaresPrestados() + " ejemplar(es) prestado(s)" : ""),
                () -> {
                    Libro libro = new Libro(codigo.getText(), titulo.getText(), autor.getText(),
                            Validar.entero(anio.getText(), "el año de edición"), editorial.getText(),
                            Validar.noNulo(categoria.getValue(), "la categoría"),
                            Validar.entero(cantidad.getText(), "la cantidad de ejemplares"));
                    if (nuevo) {
                        servicio.registrarLibro(libro);
                    } else {
                        servicio.modificarLibro(libro);
                    }
                });
        f.agregar("Código:", codigo);
        f.agregar("Título:", titulo);
        f.agregar("Autor:", autor);
        f.agregar("Año de edición:", anio);
        f.agregar("Editorial:", editorial);
        f.agregar("Categoría:", categoria);
        f.agregar("Cantidad de ejemplares:", cantidad);
        if (f.mostrar()) {
            recargar();
            estado.accept(nuevo ? "Libro " + Validar.normalizarClave(codigo.getText()) + " agregado al fondo."
                    : "Libro " + existente.getCodigo() + " modificado.");
        }
    }

    private void darDeBaja(Libro libro) {
        if (!Dialogos.confirmar("¿Dar de baja «" + libro.getTitulo() + "»?",
                "El libro " + libro.getCodigo() + " dejará de prestarse. Su historial de préstamos se conserva.")) {
            return;
        }
        if (Dialogos.ejecutar(() -> servicio.darDeBajaLibro(libro.getCodigo()))) {
            recargar();
            estado.accept("Libro " + libro.getCodigo() + " dado de baja.");
        }
    }
}
