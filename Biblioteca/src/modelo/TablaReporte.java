package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TablaReporte {
    private final String titulo;
    private final String[] columnas;
    private final List<String[]> filas = new ArrayList<>();

    public TablaReporte(String titulo, String... columnas) {
        this.titulo = Validar.texto(titulo, "el título del reporte", 200);
        if (columnas == null || columnas.length == 0) {
            throw new IllegalArgumentException("Un reporte necesita al menos una columna.");
        }
        this.columnas = columnas.clone();
    }

    public void agregarFila(String... valores) {
        if (valores == null || valores.length != columnas.length) {
            throw new IllegalArgumentException("La fila debe tener " + columnas.length + " valores.");
        }
        filas.add(valores.clone());
    }

    public String getTitulo() {
        return titulo;
    }

    public String[] getColumnas() {
        return columnas.clone();
    }

    public List<String[]> getFilas() {
        return Collections.unmodifiableList(filas);
    }

    public int cantidadFilas() {
        return filas.size();
    }

    public boolean estaVacia() {
        return filas.isEmpty();
    }
}
