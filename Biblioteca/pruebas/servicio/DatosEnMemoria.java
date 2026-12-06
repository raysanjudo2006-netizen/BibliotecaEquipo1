package servicio;

import datos.LectorDAO;
import datos.LibroDAO;
import datos.PrestamoDAO;
import estructuras.ListaPrestamos;
import excepciones.AccesoDatosException;
import excepciones.ElementoNoEncontradoException;
import modelo.Categoria;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Libro;
import modelo.Prestamo;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class DatosEnMemoria {

    static final LocalDate HOY = LocalDate.of(2026, 11, 18);
    static final ZoneId ZONA = ZoneId.of("America/Havana");

    final Map<String, Libro> libros = new LinkedHashMap<>();
    final Map<String, Lector> lectores = new LinkedHashMap<>();
    final List<Prestamo> prestamos = new ArrayList<>();
    int siguienteNumero = 318;
    boolean fallarAlDevolver;

    final LibroDAO libroDAO = new LibroDAO() {
        @Override
        public List<Libro> listar() {
            List<Libro> r = new ArrayList<>();
            for (Libro l : libros.values()) {
                r.add(conPrestados(l));
            }
            return r;
        }

        @Override
        public Optional<Libro> buscar(String codigo) {
            Libro l = libros.get(codigo);
            return l == null ? Optional.empty() : Optional.of(conPrestados(l));
        }

        @Override
        public void insertar(Libro libro) {
            libros.put(libro.getCodigo(), libro);
        }

        @Override
        public void actualizar(Libro libro) {
            Libro anterior = libros.get(libro.getCodigo());
            if (anterior == null) {
                throw new ElementoNoEncontradoException("No existe " + libro.getCodigo());
            }
            libro.setActivo(anterior.isActivo());
            libros.put(libro.getCodigo(), libro);
        }

        @Override
        public void darDeBaja(String codigo) {
            libros.get(codigo).setActivo(false);
        }
    };

    final LectorDAO lectorDAO = new LectorDAO() {
        @Override
        public List<Lector> listar() {
            return new ArrayList<>(lectores.values());
        }

        @Override
        public Optional<Lector> buscar(String carneBib) {
            return Optional.ofNullable(lectores.get(carneBib));
        }

        @Override
        public Optional<Lector> buscarPorCarneIdentidad(String carneId) {
            return lectores.values().stream().filter(l -> l.getCarneId().equals(carneId)).findFirst();
        }

        @Override
        public void insertar(Lector lector) {
            lectores.put(lector.getCarneBib(), lector);
        }

        @Override
        public void actualizar(Lector lector) {
            lectores.put(lector.getCarneBib(), lector);
        }

        @Override
        public void cambiarEstado(String carneBib, EstadoLector estado) {
            lectores.get(carneBib).setEstado(estado);
        }
    };

    final PrestamoDAO prestamoDAO = new PrestamoDAO() {
        @Override
        public ListaPrestamos cargarActivos() {
            ListaPrestamos lista = new ListaPrestamos();
            prestamos.stream().filter(p -> !p.estaDevuelto())
                    .sorted(Comparator.comparingInt(Prestamo::getNumero))
                    .forEach(p -> lista.insertarFinal(
                            new Prestamo(p.getNumero(), p.getCarneBib(), p.getCodigoLibro(), p.getFechaPrestamo())));
            return lista;
        }

        @Override
        public int insertar(String carneBib, String codigoLibro, LocalDate fecha) {
            int numero = siguienteNumero++;
            prestamos.add(new Prestamo(numero, carneBib, codigoLibro, fecha));
            return numero;
        }

        @Override
        public void registrarDevolucion(int numero, LocalDate fecha) {
            if (fallarAlDevolver) {
                throw new AccesoDatosException("Se perdió la conexión con la base de datos.");
            }
            Prestamo p = prestamos.stream().filter(x -> x.getNumero() == numero && !x.estaDevuelto())
                    .findFirst().orElseThrow(() -> new ElementoNoEncontradoException("No hay préstamo " + numero));
            p.registrarDevolucion(fecha);
        }

        @Override
        public List<Prestamo> historialDeLector(String carneBib) {
            List<Prestamo> r = new ArrayList<>();
            for (Prestamo p : prestamos) {
                if (p.getCarneBib().equals(carneBib)) {
                    r.add(p);
                }
            }
            return r;
        }
    };

    private Libro conPrestados(Libro l) {
        long prestados = prestamos.stream()
                .filter(p -> !p.estaDevuelto() && p.getCodigoLibro().equals(l.getCodigo())).count();
        l.setEjemplaresPrestados((int) prestados);
        return l;
    }

    long prestamosActivos() {
        return prestamos.stream().filter(p -> !p.estaDevuelto()).count();
    }

    static DatosEnMemoria ejemploDelEnunciado() {
        DatosEnMemoria d = new DatosEnMemoria();
        d.libro("LIT-112", "Cecilia Valdés", Categoria.LITERATURA, 3);
        d.libro("LIT-205", "El siglo de las luces", Categoria.LITERATURA, 2);
        d.libro("CIE-041", "Breve historia del tiempo", Categoria.CIENCIA, 2);
        d.libro("HIS-015", "Historia de Cuba 1492-1898", Categoria.HISTORIA, 3);
        d.libro("HIS-033", "Diario de campaña", Categoria.HISTORIA, 2);
        d.libro("INF-008", "La Edad de Oro", Categoria.INFANTIL, 4);
        d.libro("INF-019", "El principito", Categoria.INFANTIL, 2);
        d.libro("INF-024", "Cuentos de Guane", Categoria.INFANTIL, 1);
        d.libro("CON-001", "Diccionario de la lengua española", Categoria.CONSULTA, 2);

        d.lector("L-0012", "85031208764", "Yamila", "Hernández Pérez", EstadoLector.ACTIVO);
        d.lector("L-0023", "92071514321", "Reinier", "González Rodríguez", EstadoLector.ACTIVO);
        d.lector("L-0031", "78110423456", "Odalys", "Martínez Díaz", EstadoLector.ACTIVO);
        d.lector("L-0045", "01020367890", "Daniela", "Fernández Cruz", EstadoLector.ACTIVO);
        d.lector("L-0058", "95090212345", "Yoandry", "López Suárez", EstadoLector.ACTIVO);
        d.lector("L-0072", "70060898765", "Osvaldo", "Pérez Valdés", EstadoLector.SUSPENDIDO);

        Prestamo historial = new Prestamo(301, "L-0045", "LIT-112", HOY.minusDays(120), HOY.minusDays(110));
        d.prestamos.add(historial);
        d.prestamo(311, "L-0072", "INF-008", 50);
        d.prestamo(312, "L-0031", "HIS-015", 25);
        d.prestamo(313, "L-0012", "LIT-112", 8);
        d.prestamo(314, "L-0045", "CIE-041", 5);
        d.prestamo(315, "L-0023", "INF-024", 4);
        d.prestamo(316, "L-0012", "INF-019", 2);
        d.prestamo(317, "L-0012", "HIS-033", 1);
        return d;
    }

    private void libro(String codigo, String titulo, Categoria categoria, int cantidad) {
        libros.put(codigo, new Libro(codigo, titulo, "Autor", 2010, "Editorial", categoria, cantidad));
    }

    private void lector(String carne, String ci, String nombre, String apellidos, EstadoLector estado) {
        lectores.put(carne, new Lector(carne, ci, nombre, apellidos, "Viñales", null, HOY.minusDays(400), estado));
    }

    private void prestamo(int numero, String carne, String codigo, int diasAtras) {
        prestamos.add(new Prestamo(numero, carne, codigo, HOY.minusDays(diasAtras)));
    }

    BibliotecaServicio servicio() {
        return servicio(0);
    }

    BibliotecaServicio servicio(int diasDespues) {
        Clock reloj = Clock.fixed(HOY.plusDays(diasDespues).atStartOfDay(ZONA).toInstant(), ZONA);
        BibliotecaServicio s = new BibliotecaServicio(libroDAO, lectorDAO, prestamoDAO, reloj);
        s.iniciar();
        return s;
    }
}
