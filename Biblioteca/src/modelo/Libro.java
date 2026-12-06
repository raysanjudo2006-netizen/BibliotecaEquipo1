package modelo;

import excepciones.DatoInvalidoException;

import java.util.Objects;

public class Libro {
    public static final int ANIO_MINIMO = 1450;
    public static final int ANIO_MAXIMO = 2100;
    public static final int CANTIDAD_MAXIMA = 9999;

    private final String codigo;
    private String titulo;
    private String autor;
    private int anioEdicion;
    private String editorial;
    private Categoria categoria;
    private int cantidadEjemplares;
    private int ejemplaresPrestados;
    private boolean activo = true;

    public Libro(String codigo, String titulo, String autor, int anioEdicion,
                 String editorial, Categoria categoria, int cantidadEjemplares) {
        this.codigo = Validar.codigoLibro(codigo);
        setTitulo(titulo);
        setAutor(autor);
        setAnioEdicion(anioEdicion);
        setEditorial(editorial);
        setCategoria(categoria);
        setCantidadEjemplares(cantidadEjemplares);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = Validar.texto(titulo, "el título", 150);
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = Validar.texto(autor, "el autor", 100);
    }

    public int getAnioEdicion() {
        return anioEdicion;
    }

    public void setAnioEdicion(int anioEdicion) {
        this.anioEdicion = Validar.rango(anioEdicion, ANIO_MINIMO, ANIO_MAXIMO, "año de edición");
    }

    public String getEditorial() {
        return editorial;
    }

    public void setEditorial(String editorial) {
        this.editorial = Validar.texto(editorial, "la editorial", 100);
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = Validar.noNulo(categoria, "la categoría");
    }

    public int getCantidadEjemplares() {
        return cantidadEjemplares;
    }

    public void setCantidadEjemplares(int cantidadEjemplares) {
        Validar.rango(cantidadEjemplares, 0, CANTIDAD_MAXIMA, "cantidad de ejemplares");
        if (cantidadEjemplares < ejemplaresPrestados) {
            throw new DatoInvalidoException("El libro " + codigo + " tiene " + ejemplaresPrestados
                    + " ejemplar(es) prestado(s); la cantidad no puede ser menor que "
                    + ejemplaresPrestados + ".");
        }
        this.cantidadEjemplares = cantidadEjemplares;
    }

    public int getEjemplaresPrestados() {
        return ejemplaresPrestados;
    }

    public void setEjemplaresPrestados(int ejemplaresPrestados) {
        this.ejemplaresPrestados = Validar.rango(ejemplaresPrestados, 0, cantidadEjemplares,
                "ejemplares prestados");
    }

    public int getEjemplaresDisponibles() {
        return cantidadEjemplares - ejemplaresPrestados;
    }

    public boolean hayEjemplaresDisponibles() {
        return getEjemplaresDisponibles() > 0;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean sePuedePrestar() {
        return activo && !categoria.esConsulta() && hayEjemplaresDisponibles();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Libro otro && codigo.equals(otro.codigo));
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    @Override
    public String toString() {
        return codigo + " — " + titulo;
    }
}
