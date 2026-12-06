package vista;

import estructuras.ListaPrestamos;
import estructuras.NodoPrestamo;
import modelo.Prestamo;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.time.LocalDate;

public class ListaEnlazadaVista extends BorderPane {
    private static final double MARGEN = 30;
    private static final double ANCHO_DATO = 104;
    private static final double ANCHO_PUNTERO = 34;
    private static final double ANCHO_NODO = ANCHO_DATO + ANCHO_PUNTERO;
    private static final double ALTO_NODO = 58;
    private static final double SEPARACION = 50;
    private static final double Y_NODO = 62;
    private static final double ALTO_CANVAS = 172;
    private static final double ANCHO_NULL = 60;

    private static final Color VERDE = Color.web("#0b6b3a");
    private static final Color VERDE_CLARO = Color.web("#e6f2eb");
    private static final Color ROJO = Color.web("#b3261e");
    private static final Color ROJO_CLARO = Color.web("#fbe9e7");
    private static final Color DORADO = Color.web("#e0a100");
    private static final Color AZUL = Color.web("#1f5fbf");
    private static final Color GRIS = Color.web("#5f6b65");
    private static final Color FLECHA = Color.web("#2b3530");

    private static final Font FUENTE_NUMERO = Font.font("Segoe UI", FontWeight.BOLD, 16);
    private static final Font FUENTE_CARNE = Font.font("Segoe UI", FontWeight.NORMAL, 13);
    private static final Font FUENTE_ETIQUETA = Font.font("Segoe UI", FontWeight.BOLD, 13);
    private static final Font FUENTE_PEQUENA = Font.font("Segoe UI", FontWeight.NORMAL, 11);

    private final Canvas lienzo = new Canvas(600, ALTO_CANVAS);
    private final ScrollPane desplazamiento = new ScrollPane(lienzo);
    private final Label total = new Label();

    public ListaEnlazadaVista() {
        getStyleClass().add("marco-lista");
        desplazamiento.setFitToHeight(true);
        desplazamiento.setPannable(true);
        desplazamiento.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        desplazamiento.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        desplazamiento.setPrefViewportHeight(ALTO_CANVAS);
        desplazamiento.setMinHeight(ALTO_CANVAS + 18);
        desplazamiento.setStyle("-fx-background-color: white; -fx-background: white;");

        total.getStyleClass().add("contador");
        Label titulo = new Label("Lista enlazada de préstamos activos");
        titulo.getStyleClass().add("titulo-seccion");
        Region espacio = new Region();
        HBox.setHgrow(espacio, javafx.scene.layout.Priority.ALWAYS);
        HBox cabecera = new HBox(10, titulo, espacio, total);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.setPadding(new Insets(8, 12, 4, 12));

        HBox leyenda = new HBox(16,
                elementoLeyenda(VERDE_CLARO, VERDE, "Activo (en plazo)"),
                elementoLeyenda(ROJO_CLARO, ROJO, "Atrasado"),
                elementoLeyenda(Color.WHITE, DORADO, "Último insertado"),
                elementoLeyenda(Color.WHITE, AZUL, "Resultado de la consulta"));
        leyenda.setAlignment(Pos.CENTER_LEFT);
        leyenda.setPadding(new Insets(4, 12, 8, 12));

        setTop(cabecera);
        setCenter(desplazamiento);
        setBottom(leyenda);
    }

    private static HBox elementoLeyenda(Color relleno, Color borde, String texto) {
        Region cuadro = new Region();
        cuadro.getStyleClass().add("leyenda-color");
        cuadro.setStyle("-fx-background-color: " + web(relleno) + "; -fx-border-color: " + web(borde) + ";");
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("ayuda");
        HBox caja = new HBox(6, cuadro, etiqueta);
        caja.setAlignment(Pos.CENTER_LEFT);
        return caja;
    }

    private static String web(Color c) {
        return String.format("#%02x%02x%02x",
                (int) Math.round(c.getRed() * 255), (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }

    public void dibujar(ListaPrestamos lista, LocalDate hoy, int resaltado, ListaPrestamos marcados) {
        int n = lista.tamano();
        double ancho = MARGEN + Math.max(n, 0) * (ANCHO_NODO + SEPARACION) + ANCHO_NULL + MARGEN;
        lienzo.setWidth(Math.max(ancho, 600));
        GraphicsContext g = lienzo.getGraphicsContext2D();
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, lienzo.getWidth(), lienzo.getHeight());
        g.setTextBaseline(VPos.CENTER);
        g.setLineCap(StrokeLineCap.ROUND);

        total.setText(lista.estaVacia()
                ? "La lista está vacía (0 préstamos)"
                : "Total de préstamos activos: " + n);

        double xCabeza = MARGEN + (lista.estaVacia() ? ANCHO_NULL / 2 - 4 : ANCHO_DATO / 2);
        g.setFill(VERDE);
        g.setFont(FUENTE_ETIQUETA);
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("cabeza", xCabeza, 16);
        flecha(g, xCabeza, 26, xCabeza, Y_NODO - 4);

        double xResaltado = -1;
        double x = MARGEN;
        NodoPrestamo actual = lista.getCabeza();
        while (actual != null) {
            Prestamo p = actual.getDato();
            boolean atrasado = p.estaAtrasado(hoy);
            boolean esUltimo = p.getNumero() == resaltado;
            boolean marcado = marcados != null && marcados.contiene(p.getNumero());
            dibujarNodo(g, x, p, hoy, atrasado, esUltimo, marcado);
            if (esUltimo) {
                xResaltado = x;
            }
            double xPuntero = x + ANCHO_DATO + ANCHO_PUNTERO / 2;
            double yCentro = Y_NODO + ALTO_NODO / 2;
            flecha(g, xPuntero, yCentro, x + ANCHO_NODO + SEPARACION - 3, yCentro);
            x += ANCHO_NODO + SEPARACION;
            actual = actual.getSiguiente();
        }

        g.setFill(GRIS);
        g.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        g.setTextAlign(TextAlignment.LEFT);
        g.fillText("null", x + 2, Y_NODO + ALTO_NODO / 2);

        if (lista.estaVacia()) {
            g.setFont(FUENTE_CARNE);
            g.fillText("No hay préstamos activos: la cabeza apunta a null.", x + 60, Y_NODO + ALTO_NODO / 2);
        }

        desplazarHasta(xResaltado);
    }

    private void dibujarNodo(GraphicsContext g, double x, Prestamo p, LocalDate hoy,
                             boolean atrasado, boolean esUltimo, boolean marcado) {
        Color borde = atrasado ? ROJO : VERDE;
        Color relleno = atrasado ? ROJO_CLARO : VERDE_CLARO;

        if (esUltimo) {
            g.setStroke(DORADO);
            g.setLineWidth(4);
            g.strokeRoundRect(x - 6, Y_NODO - 6, ANCHO_NODO + 12, ALTO_NODO + 12, 14, 14);
            g.setFill(DORADO);
            g.setFont(FUENTE_PEQUENA);
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText("▼ último insertado", x + ANCHO_NODO / 2 + 30, Y_NODO - 16);
        }
        if (marcado) {
            g.setStroke(AZUL);
            g.setLineWidth(2);
            g.setLineDashes(6, 4);
            g.strokeRoundRect(x - 10, Y_NODO - 10, ANCHO_NODO + 20, ALTO_NODO + 20, 16, 16);
            g.setLineDashes(null);
        }

        g.setFill(relleno);
        g.fillRoundRect(x, Y_NODO, ANCHO_NODO, ALTO_NODO, 8, 8);
        g.setStroke(borde);
        g.setLineWidth(2);
        g.strokeRoundRect(x, Y_NODO, ANCHO_NODO, ALTO_NODO, 8, 8);
        g.strokeLine(x + ANCHO_DATO, Y_NODO, x + ANCHO_DATO, Y_NODO + ALTO_NODO);

        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(borde);
        g.setFont(FUENTE_NUMERO);
        g.fillText("N.º " + p.getNumero(), x + ANCHO_DATO / 2, Y_NODO + 20);
        g.setFill(Color.web("#1f2a24"));
        g.setFont(FUENTE_CARNE);
        g.fillText(p.getCarneBib(), x + ANCHO_DATO / 2, Y_NODO + 41);

        g.setFill(FLECHA);
        double cx = x + ANCHO_DATO + ANCHO_PUNTERO / 2;
        double cy = Y_NODO + ALTO_NODO / 2;
        g.fillOval(cx - 4, cy - 4, 8, 8);
        g.setFill(GRIS);
        g.setFont(FUENTE_PEQUENA);
        g.fillText("sig.", cx, Y_NODO + 12);

        g.setFont(FUENTE_PEQUENA);
        if (atrasado) {
            g.setFill(ROJO);
            g.fillText(p.diasAtraso(hoy) + " días de atraso", x + ANCHO_DATO / 2, Y_NODO + ALTO_NODO + 16);
        } else {
            g.setFill(GRIS);
            g.fillText("vence " + Formato.fecha(p.getFechaPrevistaDevolucion()), x + ANCHO_DATO / 2,
                    Y_NODO + ALTO_NODO + 16);
        }
    }

    private static void flecha(GraphicsContext g, double x1, double y1, double x2, double y2) {
        g.setStroke(FLECHA);
        g.setFill(FLECHA);
        g.setLineWidth(1.8);
        g.strokeLine(x1, y1, x2, y2);
        double angulo = Math.atan2(y2 - y1, x2 - x1);
        double largo = 9;
        double abertura = Math.toRadians(25);
        g.fillPolygon(
                new double[]{x2, x2 - largo * Math.cos(angulo - abertura), x2 - largo * Math.cos(angulo + abertura)},
                new double[]{y2, y2 - largo * Math.sin(angulo - abertura), y2 - largo * Math.sin(angulo + abertura)},
                3);
    }

    private void desplazarHasta(double xNodo) {
        if (xNodo < 0) {
            return;
        }
        Platform.runLater(() -> {
            double visible = desplazamiento.getViewportBounds().getWidth();
            double sobrante = lienzo.getWidth() - visible;
            if (sobrante <= 0) {
                return;
            }
            double objetivo = xNodo + ANCHO_NODO / 2 - visible / 2;
            desplazamiento.setHvalue(Math.max(0, Math.min(1, objetivo / sobrante)));
        });
    }
}
