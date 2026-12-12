package vista;

import modelo.TablaReporte;
import servicio.ReporteServicio;
import servicio.ReporteServicio.TipoReporte;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ReportesPestana extends Tab {
    private final ReporteServicio servicio;
    private final ComboBox<TipoReporte> tipo = new ComboBox<>(FXCollections.observableArrayList(TipoReporte.values()));
    private final TableView<String[]> tabla = new TableView<>();
    private final Label titulo = new Label();
    private final Label resumen = new Label();

    public ReportesPestana(ReporteServicio servicio) {
        super("Reportes");
        this.servicio = servicio;
        setClosable(false);

        tipo.setValue(TipoReporte.ATRASADOS);
        tipo.valueProperty().addListener((o, a, b) -> generar());

        HBox barra = new HBox(10, new Label("Reporte:"), tipo);
        barra.setAlignment(Pos.CENTER_LEFT);
        titulo.getStyleClass().add("titulo-seccion");
        resumen.getStyleClass().add("ayuda");
        tabla.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        Tablas.sinFilas(tabla, "El reporte no tiene filas.");

        VBox contenido = new VBox(10, barra, titulo, tabla, resumen);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        contenido.getStyleClass().add("contenido-pestana");
        setContent(contenido);

        setOnSelectionChanged(e -> {
            if (isSelected()) {
                generar();
            }
        });
        generar();
    }

    private void generar() {
        TipoReporte t = tipo.getValue();
        if (t == null) {
            return;
        }
        Dialogos.ejecutar(() -> servicio.generar(t, servicio.hoy())).ifPresent(this::mostrar);
    }

    private void mostrar(TablaReporte reporte) {
        tabla.getColumns().clear();
        String[] columnas = reporte.getColumnas();
        for (int i = 0; i < columnas.length; i++) {
            final int indice = i;
            TableColumn<String[], String> c = new TableColumn<>(columnas[i]);
            c.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue()[indice]));
            int largo = columnas[i].length();
            for (String[] fila : reporte.getFilas()) {
                largo = Math.max(largo, fila[indice].length());
            }
            c.setPrefWidth(Math.min(420, largo * 8 + 30));
            tabla.getColumns().add(c);
        }
        tabla.setItems(FXCollections.observableArrayList(reporte.getFilas()));
        titulo.setText(reporte.getTitulo());
        resumen.setText(reporte.cantidadFilas() + " fila(s).");
    }
}
