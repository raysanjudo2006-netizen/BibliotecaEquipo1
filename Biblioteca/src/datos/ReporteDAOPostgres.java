package datos;

import modelo.Categoria;
import modelo.Prestamo;
import modelo.TablaReporte;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ReporteDAOPostgres implements ReporteDAO {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConexionBD conexion;

    public ReporteDAOPostgres(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public TablaReporte prestamosAtrasados(LocalDate fecha) {
        TablaReporte t = new TablaReporte("Préstamos atrasados al " + FECHA.format(fecha),
                "N.º préstamo", "Carné", "Lector", "Código", "Título", "Fecha prevista", "Días de atraso");
        try (Connection c = conexion.abrir()) {
            Map<String, String> titulos = cargarTitulosLibros(c);
            Map<String, String[]> lectores = cargarLectores(c);
            List<Object[]> filas = new ArrayList<>();

            String sql = "SELECT num_prestamo, carne_bib, codigo, fecha_prestamo "
                    + "FROM prestamo WHERE fecha_real_devolucion IS NULL";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate fechaPrestamo = rs.getDate("fecha_prestamo").toLocalDate();
                    LocalDate fechaPrevista = fechaPrestamo.plusDays(Prestamo.DIAS_PLAZO);
                    if (fecha.isAfter(fechaPrevista)) {
                        int num = rs.getInt("num_prestamo");
                        String carne = rs.getString("carne_bib");
                        String codigo = rs.getString("codigo");
                        long diasAtraso = ChronoUnit.DAYS.between(fechaPrevista, fecha);
                        String nombreLector = lectores.containsKey(carne) ? lectores.get(carne)[0] : "";
                        String tituloLibro = titulos.getOrDefault(codigo, "");
                        filas.add(new Object[]{num, carne, nombreLector, codigo, tituloLibro, fechaPrevista, diasAtraso});
                    }
                }
            }

            filas.sort(Comparator.<Object[]>comparingLong(f -> (long) f[6]).reversed()
                    .thenComparingInt(f -> (int) f[0]));
            for (Object[] f : filas) {
                t.agregarFila(
                        String.valueOf(f[0]),
                        (String) f[1],
                        (String) f[2],
                        (String) f[3],
                        (String) f[4],
                        FECHA.format((LocalDate) f[5]),
                        String.valueOf(f[6]));
            }
            return t;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "consultar los préstamos atrasados");
        }
    }

    @Override
    public int totalPrestamosActivos() {
        String sql = "SELECT num_prestamo FROM prestamo WHERE fecha_real_devolucion IS NULL";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int total = 0;
            while (rs.next()) {
                total++;
            }
            return total;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "contar los préstamos activos");
        }
    }

    @Override
    public TablaReporte lectoresMorosos(LocalDate fecha) {
        TablaReporte t = new TablaReporte("Lectores morosos al " + FECHA.format(fecha),
                "Carné", "Lector", "Estado", "Préstamos atrasados", "Mayor atraso (días)");
        try (Connection c = conexion.abrir()) {
            Map<String, String[]> lectores = cargarLectores(c);
            Map<String, long[]> acumulado = new HashMap<>();

            String sql = "SELECT carne_bib, fecha_prestamo FROM prestamo WHERE fecha_real_devolucion IS NULL";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate fechaPrevista = rs.getDate("fecha_prestamo").toLocalDate().plusDays(Prestamo.DIAS_PLAZO);
                    if (fecha.isAfter(fechaPrevista)) {
                        String carne = rs.getString("carne_bib");
                        long atraso = ChronoUnit.DAYS.between(fechaPrevista, fecha);
                        long[] datos = acumulado.computeIfAbsent(carne, k -> new long[]{0, 0});
                        datos[0]++;
                        if (atraso > datos[1]) {
                            datos[1] = atraso;
                        }
                    }
                }
            }

            var ordenados = new ArrayList<>(acumulado.entrySet());
            ordenados.sort((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1]));

            for (Map.Entry<String, long[]> entry : ordenados) {
                String carne = entry.getKey();
                String[] info = lectores.getOrDefault(carne, new String[]{"", ""});
                t.agregarFila(
                        carne,
                        info[0],
                        info[1],
                        String.valueOf(entry.getValue()[0]),
                        String.valueOf(entry.getValue()[1]));
            }
            return t;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "consultar los lectores morosos");
        }
    }

    @Override
    public TablaReporte librosDisponibles() {
        TablaReporte t = new TablaReporte("Libros con ejemplares disponibles para préstamo a domicilio",
                "Código", "Título", "Autor", "Categoría", "Ejemplares", "Disponibles");
        try (Connection c = conexion.abrir()) {
            Map<String, Integer> prestados = contarPrestamosPorLibro(c, true);
            String sql = "SELECT codigo, titulo, autor, categoria, cantidad_ejemplares "
                    + "FROM libro WHERE activo = TRUE AND categoria <> '" + Categoria.CONSULTA.getValorBD() + "' "
                    + "ORDER BY categoria, titulo";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String codigo = rs.getString("codigo");
                    int cantidad = rs.getInt("cantidad_ejemplares");
                    int disponibles = cantidad - prestados.getOrDefault(codigo, 0);
                    if (disponibles > 0) {
                        t.agregarFila(
                                codigo,
                                rs.getString("titulo"),
                                rs.getString("autor"),
                                rs.getString("categoria"),
                                String.valueOf(cantidad),
                                String.valueOf(disponibles));
                    }
                }
            }
            return t;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "consultar los libros disponibles");
        }
    }

    @Override
    public TablaReporte librosMasPrestados(int cantidad) {
        TablaReporte t = new TablaReporte("Los " + cantidad + " libros más prestados",
                "Código", "Título", "Veces prestado");
        try (Connection c = conexion.abrir()) {
            Map<String, String> titulos = cargarTitulosLibros(c);
            Map<String, Integer> conteo = contarPrestamosPorLibro(c, false);

            var ordenados = new ArrayList<>(conteo.entrySet());
            ordenados.sort((a, b) -> {
                int cmp = Integer.compare(b.getValue(), a.getValue());
                return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
            });

            int limite = Math.min(cantidad, ordenados.size());
            for (int i = 0; i < limite; i++) {
                Map.Entry<String, Integer> entry = ordenados.get(i);
                String codigo = entry.getKey();
                t.agregarFila(codigo, titulos.getOrDefault(codigo, ""), String.valueOf(entry.getValue()));
            }
            return t;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "consultar los libros más prestados");
        }
    }

    @Override
    public TablaReporte prestamosPorCategoria(LocalDate fecha) {
        TablaReporte t = new TablaReporte("Préstamos por categoría y estado",
                "Categoría", "Activos", "Atrasados", "Devueltos", "Total");
        try (Connection c = conexion.abrir()) {
            Map<String, String> categorias = cargarCategoriasLibros(c);
            Map<String, int[]> conteos = new TreeMap<>();

            String sql = "SELECT codigo, fecha_prestamo, fecha_real_devolucion FROM prestamo";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String categoria = categorias.get(rs.getString("codigo"));
                    if (categoria == null) {
                        continue;
                    }
                    int[] fila = conteos.computeIfAbsent(categoria, k -> new int[4]);
                    Date dev = rs.getDate("fecha_real_devolucion");
                    if (dev != null) {
                        fila[2]++; // devueltos
                    } else if (fecha.isAfter(rs.getDate("fecha_prestamo").toLocalDate().plusDays(Prestamo.DIAS_PLAZO))) {
                        fila[1]++; // atrasados
                    } else {
                        fila[0]++; // activos
                    }
                    fila[3]++; // total
                }
            }

            for (Map.Entry<String, int[]> entry : conteos.entrySet()) {
                int[] v = entry.getValue();
                t.agregarFila(
                        entry.getKey(),
                        String.valueOf(v[0]),
                        String.valueOf(v[1]),
                        String.valueOf(v[2]),
                        String.valueOf(v[3]));
            }
            return t;
        } catch (SQLException e) {
            throw ErroresSQL.traducir(e, "consultar los préstamos por categoría");
        }
    }

    private static Map<String, String> cargarTitulosLibros(Connection c) throws SQLException {
        Map<String, String> mapa = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT codigo, titulo FROM libro");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getString("codigo"), rs.getString("titulo"));
            }
        }
        return mapa;
    }

    private static Map<String, String> cargarCategoriasLibros(Connection c) throws SQLException {
        Map<String, String> mapa = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT codigo, categoria FROM libro");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getString("codigo"), rs.getString("categoria"));
            }
        }
        return mapa;
    }

    private static Map<String, String[]> cargarLectores(Connection c) throws SQLException {
        Map<String, String[]> mapa = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT carne_bib, nombre, apellidos, estado FROM lector");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getString("carne_bib"),
                        new String[]{rs.getString("nombre") + " " + rs.getString("apellidos"),
                                rs.getString("estado")});
            }
        }
        return mapa;
    }

    private static Map<String, Integer> contarPrestamosPorLibro(Connection c, boolean soloActivos) throws SQLException {
        Map<String, Integer> conteo = new HashMap<>();
        String sql = soloActivos
                ? "SELECT codigo FROM prestamo WHERE fecha_real_devolucion IS NULL"
                : "SELECT codigo FROM prestamo";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String codigo = rs.getString("codigo");
                conteo.put(codigo, conteo.getOrDefault(codigo, 0) + 1);
            }
        }
        return conteo;
    }
}
