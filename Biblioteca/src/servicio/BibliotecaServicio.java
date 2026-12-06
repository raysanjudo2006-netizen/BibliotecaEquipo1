package servicio;

import datos.LectorDAO;
import datos.LibroDAO;
import datos.PrestamoDAO;
import estructuras.ListaPrestamos;
import estructuras.NodoPrestamo;
import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Libro;
import modelo.Prestamo;
import modelo.Validar;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class BibliotecaServicio {
    public static final int MAXIMO_PRESTAMOS_ACTIVOS = 3;

    private final LibroDAO libroDAO;
    private final LectorDAO lectorDAO;
    private final PrestamoDAO prestamoDAO;
    private final Clock reloj;

    private ListaPrestamos lista = new ListaPrestamos();
    private int ultimoInsertado;

    public BibliotecaServicio(LibroDAO libroDAO, LectorDAO lectorDAO, PrestamoDAO prestamoDAO, Clock reloj) {
        this.libroDAO = Validar.noNulo(libroDAO, "el acceso a libros");
        this.lectorDAO = Validar.noNulo(lectorDAO, "el acceso a lectores");
        this.prestamoDAO = Validar.noNulo(prestamoDAO, "el acceso a préstamos");
        this.reloj = Validar.noNulo(reloj, "el reloj");
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    public int iniciar() {
        lista = prestamoDAO.cargarActivos();
        ultimoInsertado = 0;
        return aplicarSuspensiones();
    }

    public ListaPrestamos getLista() {
        return lista;
    }

    public int getUltimoInsertado() {
        return ultimoInsertado;
    }

    public Prestamo registrarPrestamo(String carneBib, String codigoLibro) {
        String carne = Validar.carneBiblioteca(carneBib);
        String codigo = Validar.codigoLibro(codigoLibro);

        Lector lector = lectorDAO.buscar(carne).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún lector con el carné " + carne + "."));

        if (!lector.estaActivo()) {
            throw new ReglaNegocioException("El lector " + carne + " (" + lector.getNombreCompleto()
                    + ") está suspendido y no puede recibir préstamos.");
        }
        Prestamo moroso = primerPrestamoQueSuspende(carne);
        if (moroso != null) {
            lectorDAO.cambiarEstado(carne, EstadoLector.SUSPENDIDO);
            throw new ReglaNegocioException("El lector " + carne + " tiene el préstamo " + moroso.getNumero()
                    + " con " + moroso.diasAtraso(hoy()) + " días de atraso: queda suspendido y no puede recibir préstamos.");
        }

        int activos = lista.contarPorLector(carne);
        if (activos >= MAXIMO_PRESTAMOS_ACTIVOS) {
            throw new ReglaNegocioException("El lector " + carne + " ya tiene " + activos
                    + " préstamos activos; nadie puede tener más de " + MAXIMO_PRESTAMOS_ACTIVOS + ".");
        }

        Libro libro = libroDAO.buscar(codigo).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún libro con el código " + codigo + "."));
        if (!libro.isActivo()) {
            throw new ReglaNegocioException("El libro " + codigo + " («" + libro.getTitulo()
                    + "») está dado de baja y no se puede prestar.");
        }

        if (libro.getCategoria().esConsulta()) {
            throw new ReglaNegocioException("El libro " + codigo + " («" + libro.getTitulo()
                    + "») es de consulta: los diccionarios y enciclopedias no salen a domicilio.");
        }

        if (!libro.hayEjemplaresDisponibles()) {
            throw new ReglaNegocioException("No quedan ejemplares disponibles de «" + libro.getTitulo()
                    + "» (" + codigo + "): todos sus ejemplares (" + libro.getCantidadEjemplares() + ") están prestados.");
        }

        LocalDate fecha = hoy();
        int numero = prestamoDAO.insertar(carne, codigo, fecha);
        Prestamo prestamo = new Prestamo(numero, carne, codigo, fecha);
        prestamo.setTituloLibro(libro.getTitulo());
        prestamo.setNombreLector(lector.getNombreCompleto());
        lista.insertarFinal(prestamo);
        ultimoInsertado = numero;
        return prestamo;
    }

    public Prestamo registrarDevolucion(int numero) {
        Validar.numeroPrestamo(numero);
        Prestamo prestamo = lista.buscar(numero);
        LocalDate fecha = hoy();
        prestamoDAO.registrarDevolucion(numero, fecha);
        lista.eliminar(numero);
        prestamo.registrarDevolucion(fecha);
        if (ultimoInsertado == numero) {
            ultimoInsertado = 0;
        }
        return prestamo;
    }

    public ListaPrestamos prestamosDeLector(String carneBib) {
        String carne = Validar.carneBiblioteca(carneBib);
        lectorDAO.buscar(carne).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún lector con el carné " + carne + "."));
        return lista.buscarPorLector(carne);
    }

    public ListaPrestamos prestamosAtrasados(LocalDate fecha) {
        return lista.obtenerAtrasados(Validar.noNulo(fecha, "la fecha"));
    }

    public int totalPrestamosActivos() {
        return lista.tamano();
    }

    public List<Prestamo> historialDeLector(String carneBib) {
        String carne = Validar.carneBiblioteca(carneBib);
        lectorDAO.buscar(carne).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún lector con el carné " + carne + "."));
        return prestamoDAO.historialDeLector(carne);
    }

    public int aplicarSuspensiones() {
        LocalDate hoy = hoy();
        int suspendidos = 0;
        NodoPrestamo actual = lista.getCabeza();
        while (actual != null) {
            Prestamo p = actual.getDato();
            if (p.provocaSuspension(hoy)) {
                Lector lector = lectorDAO.buscar(p.getCarneBib()).orElse(null);
                if (lector != null && lector.estaActivo()) {
                    lectorDAO.cambiarEstado(lector.getCarneBib(), EstadoLector.SUSPENDIDO);
                    suspendidos++;
                }
            }
            actual = actual.getSiguiente();
        }
        return suspendidos;
    }

    private Prestamo primerPrestamoQueSuspende(String carne) {
        LocalDate hoy = hoy();
        NodoPrestamo actual = lista.getCabeza();
        while (actual != null) {
            Prestamo p = actual.getDato();
            if (p.getCarneBib().equals(carne) && p.provocaSuspension(hoy)) {
                return p;
            }
            actual = actual.getSiguiente();
        }
        return null;
    }

    public List<Libro> listarLibros() {
        return libroDAO.listar();
    }

    public Libro buscarLibro(String codigo) {
        String cod = Validar.codigoLibro(codigo);
        return libroDAO.buscar(cod).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún libro con el código " + cod + "."));
    }

    public void registrarLibro(Libro libro) {
        Validar.noNulo(libro, "el libro");
        if (libroDAO.buscar(libro.getCodigo()).isPresent()) {
            throw new DatoInvalidoException("Ya existe un libro con el código " + libro.getCodigo() + ".");
        }
        libro.setActivo(true);
        libroDAO.insertar(libro);
    }

    public void modificarLibro(Libro libro) {
        Validar.noNulo(libro, "el libro");
        Libro guardado = buscarLibro(libro.getCodigo());
        if (libro.getCantidadEjemplares() < guardado.getEjemplaresPrestados()) {
            throw new ReglaNegocioException("El libro " + libro.getCodigo() + " tiene "
                    + guardado.getEjemplaresPrestados() + " ejemplar(es) prestado(s); la cantidad no puede ser menor que "
                    + guardado.getEjemplaresPrestados() + ".");
        }
        libroDAO.actualizar(libro);
    }

    public void darDeBajaLibro(String codigo) {
        Libro libro = buscarLibro(codigo);
        if (!libro.isActivo()) {
            throw new ReglaNegocioException("El libro " + libro.getCodigo() + " ya estaba dado de baja.");
        }
        if (libro.getEjemplaresPrestados() > 0) {
            throw new ReglaNegocioException("No se puede dar de baja «" + libro.getTitulo() + "»: tiene "
                    + libro.getEjemplaresPrestados() + " ejemplar(es) prestado(s). Espere a que se devuelvan.");
        }
        libroDAO.darDeBaja(libro.getCodigo());
    }

    public List<Lector> listarLectores() {
        return lectorDAO.listar();
    }

    public Lector buscarLector(String carneBib) {
        String carne = Validar.carneBiblioteca(carneBib);
        return lectorDAO.buscar(carne).orElseThrow(() ->
                new ElementoNoEncontradoException("No existe ningún lector con el carné " + carne + "."));
    }

    public void registrarLector(Lector lector) {
        Validar.noNulo(lector, "el lector");
        if (lectorDAO.buscar(lector.getCarneBib()).isPresent()) {
            throw new DatoInvalidoException("Ya existe un lector con el carné " + lector.getCarneBib() + ".");
        }
        lectorDAO.buscarPorCarneIdentidad(lector.getCarneId()).ifPresent(otro -> {
            throw new DatoInvalidoException("El carné de identidad " + lector.getCarneId()
                    + " ya pertenece al lector " + otro.getCarneBib() + " (" + otro.getNombreCompleto() + ").");
        });
        lectorDAO.insertar(lector);
    }

    public void modificarLector(Lector lector) {
        Validar.noNulo(lector, "el lector");
        Lector guardado = buscarLector(lector.getCarneBib());
        lectorDAO.buscarPorCarneIdentidad(lector.getCarneId()).ifPresent(otro -> {
            if (!otro.getCarneBib().equals(lector.getCarneBib())) {
                throw new DatoInvalidoException("El carné de identidad " + lector.getCarneId()
                        + " ya pertenece al lector " + otro.getCarneBib() + " (" + otro.getNombreCompleto() + ").");
            }
        });
        lector.setEstado(guardado.getEstado());
        lectorDAO.actualizar(lector);
    }

    public void suspenderLector(String carneBib) {
        Lector lector = buscarLector(carneBib);
        if (!lector.estaActivo()) {
            throw new ReglaNegocioException("El lector " + lector.getCarneBib() + " ya está suspendido.");
        }
        lectorDAO.cambiarEstado(lector.getCarneBib(), EstadoLector.SUSPENDIDO);
    }

    public void reactivarLector(String carneBib) {
        Lector lector = buscarLector(carneBib);
        if (lector.estaActivo()) {
            throw new ReglaNegocioException("El lector " + lector.getCarneBib() + " ya está activo.");
        }
        Prestamo moroso = primerPrestamoQueSuspende(lector.getCarneBib());
        if (moroso != null) {
            throw new ReglaNegocioException("No se puede reactivar a " + lector.getNombreCompleto()
                    + ": el préstamo " + moroso.getNumero() + " («" + moroso.getTituloLibro() + "») lleva "
                    + moroso.diasAtraso(hoy()) + " días de atraso. Debe devolverlo primero.");
        }
        lectorDAO.cambiarEstado(lector.getCarneBib(), EstadoLector.ACTIVO);
    }
}
