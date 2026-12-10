package vista;

import estructuras.ListaPrestamos;
import modelo.Prestamo;
import servicio.BibliotecaServicio;
import modelo.Validar;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.function.Consumer;

public class PrestamosPestana extends Tab {
    private static final PseudoClass ATRASADO = PseudoClass.getPseudoClass("atrasado");

    private final BibliotecaServicio servicio;
    private final Consumer<String> estado;

    private final ListaEnlazadaVista dibujo = new ListaEnlazadaVista();
    private final TableView<Prestamo> tabla = new TableView<>();
    private final Label tituloTabla = new Label();

    private final TextField campoCarne = new TextField();
    private final TextField campoCodigo = new TextField();
    private final TextField campoNumero = new TextField();
    private final TextField campoCarneConsulta = new TextField();
    private final DatePicker fechaAtrasados;

    private ListaPrestamos consultaActual;
    private String descripcionConsulta;

    public PrestamosPestana(BibliotecaServicio servicio, Consumer<String> estado) {
        super("Préstamos");
        this.servicio = servicio;
        this.estado = estado;
        this.fechaAtrasados = Formato.selectorFecha(servicio.hoy());
        setClosable(false);

        SplitPane division = new SplitPane(panelIzquierdo(), panelDerecho());
        division.setDividerPositions(0.27);
        setContent(division);
        refrescar();
    }

    private ScrollPane panelIzquierdo() {
        campoCarne.setPromptText("L-0045");
        campoCodigo.setPromptText("LIT-112");
        Button registrar = new Button("Registrar préstamo");
        registrar.getStyleClass().add("boton-principal");
        registrar.setMaxWidth(Double.MAX_VALUE);
        registrar.setOnAction(e -> registrarPrestamo());
        campoCodigo.setOnAction(e -> registrarPrestamo());
        VBox nuevo = tarjeta("Nuevo préstamo",
                "El préstamo se agrega al final de la lista y vence a los 15 días.",
                formulario("Carné del lector:", campoCarne, "Código del libro:", campoCodigo), registrar);

        campoNumero.setPromptText("318");
        Button devolver = new Button("Registrar devolución");
        devolver.getStyleClass().add("boton-principal");
        devolver.setMaxWidth(Double.MAX_VALUE);
        devolver.setOnAction(e -> registrarDevolucion());
        campoNumero.setOnAction(e -> registrarDevolucion());
        VBox devolucion = tarjeta("Devolución",
                "Escriba el número del préstamo: su nodo se elimina de la lista.",
                formulario("N.º de préstamo:", campoNumero), devolver);

        campoCarneConsulta.setPromptText("L-0012");
        Button porLector = new Button("Préstamos del lector");
        porLector.setMaxWidth(Double.MAX_VALUE);
        porLector.setOnAction(e -> consultarPorLector());
        campoCarneConsulta.setOnAction(e -> consultarPorLector());
        Button atrasados = new Button("Atrasados a esa fecha");
        atrasados.setMaxWidth(Double.MAX_VALUE);
        atrasados.setOnAction(e -> consultarAtrasados());
        fechaAtrasados.setMaxWidth(Double.MAX_VALUE);
        Button todos = new Button("Mostrar todos los activos");
        todos.setMaxWidth(Double.MAX_VALUE);
        todos.setOnAction(e -> {
            consultaActual = null;
            refrescar();
        });
        VBox consultas = tarjeta("Consultas", "Los resultados se marcan en azul en el dibujo.",
                formulario("Carné del lector:", campoCarneConsulta), porLector,
                formulario("Fecha:", fechaAtrasados), atrasados, todos);

        VBox panel = new VBox(12, nuevo, devolucion, consultas);
        panel.getStyleClass().add("panel-izquierdo");
        ScrollPane sp = new ScrollPane(panel);
        sp.setFitToWidth(true);
        sp.setMinWidth(280);
        return sp;
    }

    private static VBox tarjeta(String titulo, String ayuda, javafx.scene.Node... contenido) {
        Label t = new Label(titulo);
        t.getStyleClass().add("titulo-seccion");
        Label a = new Label(ayuda);
        a.getStyleClass().add("ayuda");
        a.setWrapText(true);
        VBox caja = new VBox(8, t, a);
        caja.getChildren().addAll(contenido);
        caja.getStyleClass().add("panel-tarjeta");
        return caja;
    }

    private static GridPane formulario(Object... etiquetasYCampos) {
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(6);
        for (int i = 0; i < etiquetasYCampos.length; i += 2) {
            g.add(new Label((String) etiquetasYCampos[i]), 0, i / 2);
            javafx.scene.Node campo = (javafx.scene.Node) etiquetasYCampos[i + 1];
            GridPane.setHgrow(campo, Priority.ALWAYS);
            g.add(campo, 1, i / 2);
        }
        return g;
    }

    private BorderPane panelDerecho() {
        tabla.getColumns().add(Tablas.columnaNumero("N.º", Prestamo::getNumero, 60));
        tabla.getColumns().add(Tablas.columna("Carné", Prestamo::getCarneBib, 75));
        tabla.getColumns().add(Tablas.columna("Lector", Prestamo::getNombreLector, 180));
        tabla.getColumns().add(Tablas.columna("Código", Prestamo::getCodigoLibro, 75));
        tabla.getColumns().add(Tablas.columna("Título", Prestamo::getTituloLibro, 200));
        tabla.getColumns().add(Tablas.columna("Préstamo", p -> Formato.fecha(p.getFechaPrestamo()), 90));
        tabla.getColumns().add(Tablas.columna("Vence", p -> Formato.fecha(p.getFechaPrevistaDevolucion()), 90));
        tabla.getColumns().add(Tablas.columna("Estado", p -> p.getEstado(servicio.hoy()).getEtiqueta(), 80));
        tabla.getColumns().add(Tablas.columnaNumero("Días de atraso", p -> p.diasAtraso(servicio.hoy()), 100));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Prestamo p, boolean vacio) {
                super.updateItem(p, vacio);
                pseudoClassStateChanged(ATRASADO, !vacio && p != null && p.estaAtrasado(servicio.hoy()));
            }
        });
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, viejo, nuevo) -> {
            if (nuevo != null) {
                campoNumero.setText(String.valueOf(nuevo.getNumero()));
            }
        });
        Tablas.sinFilas(tabla, "No hay préstamos que mostrar.");
        tituloTabla.getStyleClass().add("titulo-seccion");

        VBox abajo = new VBox(6, tituloTabla, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        BorderPane derecho = new BorderPane();
        derecho.setTop(dibujo);
        derecho.setCenter(abajo);
        BorderPane.setMargin(abajo, new Insets(10, 0, 0, 0));
        derecho.getStyleClass().add("contenido-pestana");
        return derecho;
    }

    private void registrarPrestamo() {
        Dialogos.ejecutar(() -> servicio.registrarPrestamo(campoCarne.getText(), campoCodigo.getText()))
                .ifPresent(p -> {
                    consultaActual = null;
                    refrescar();
                    campoCarne.clear();
                    campoCodigo.clear();
                    estado.accept("Préstamo " + p.getNumero() + " registrado: " + p.getCarneBib() + " se lleva «"
                            + p.getTituloLibro() + "». Debe devolverlo el " + Formato.fecha(p.getFechaPrevistaDevolucion()) + ".");
                });
    }

    private void registrarDevolucion() {
        Dialogos.ejecutar(() -> {
            int numero = Validar.entero(campoNumero.getText(), "el número de préstamo");
            Prestamo p = servicio.getLista().buscar(numero);
            if (!Dialogos.confirmar("¿Registrar la devolución del préstamo " + numero + "?",
                    p.getNombreLector() + " (" + p.getCarneBib() + ") devuelve «" + p.getTituloLibro()
                            + "». El nodo " + numero + " se eliminará de la lista.")) {
                return;
            }
            Prestamo devuelto = servicio.registrarDevolucion(numero);
            if (consultaActual != null && consultaActual.contiene(numero)) {
                consultaActual.eliminar(numero);
            }
            refrescar();
            campoNumero.clear();
            estado.accept("Devolución registrada: préstamo " + devuelto.getNumero() + " («" + devuelto.getTituloLibro()
                    + "»). El libro recupera un ejemplar disponible.");
        });
    }

    private void consultarPorLector() {
        Dialogos.ejecutar(() -> servicio.prestamosDeLector(campoCarneConsulta.getText())).ifPresent(r -> {
            consultaActual = r;
            descripcionConsulta = "Préstamos activos del lector " + Validar.normalizarClave(campoCarneConsulta.getText());
            refrescar();
        });
    }

    private void consultarAtrasados() {
        LocalDate fecha;
        try {
            fecha = Formato.valor(fechaAtrasados);
        } catch (RuntimeException e) {
            Dialogos.mostrarError(e);
            return;
        }
        Dialogos.ejecutar(() -> servicio.prestamosAtrasados(fecha)).ifPresent(r -> {
            consultaActual = r;
            descripcionConsulta = "Préstamos atrasados al " + Formato.fecha(fecha);
            refrescar();
        });
    }

    public void refrescar() {
        ListaPrestamos lista = servicio.getLista();
        dibujo.dibujar(lista, servicio.hoy(), servicio.getUltimoInsertado(), consultaActual);
        ListaPrestamos mostrar = consultaActual == null ? lista : consultaActual;
        tabla.setItems(FXCollections.observableArrayList(mostrar.aArreglo()));
        String descripcion = consultaActual == null ? "Todos los préstamos activos" : descripcionConsulta;
        tituloTabla.setText(descripcion + " (" + mostrar.tamano() + ")");
    }
}
