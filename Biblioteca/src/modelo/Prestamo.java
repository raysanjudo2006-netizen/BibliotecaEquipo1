package modelo;

import excepciones.DatoInvalidoException;
import excepciones.ReglaNegocioException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class Prestamo {
    public static final int DIAS_PLAZO = 15;
    public static final int DIAS_PARA_SUSPENDER = 30;

    private final int numero;
    private final String carneBib;
    private final String codigoLibro;
    private final LocalDate fechaPrestamo;
    private LocalDate fechaRealDevolucion;

    private String tituloLibro;
    private String nombreLector;

    public Prestamo(int numero, String carneBib, String codigoLibro, LocalDate fechaPrestamo) {
        this(numero, carneBib, codigoLibro, fechaPrestamo, null);
    }

    public Prestamo(int numero, String carneBib, String codigoLibro, LocalDate fechaPrestamo,
                    LocalDate fechaRealDevolucion) {
        this.numero = Validar.numeroPrestamo(numero);
        this.carneBib = Validar.carneBiblioteca(carneBib);
        this.codigoLibro = Validar.codigoLibro(codigoLibro);
        this.fechaPrestamo = Validar.noNulo(fechaPrestamo, "la fecha del préstamo");
        if (fechaRealDevolucion != null && fechaRealDevolucion.isBefore(fechaPrestamo)) {
            throw new DatoInvalidoException("La fecha de devolución no puede ser anterior a la del préstamo.");
        }
        this.fechaRealDevolucion = fechaRealDevolucion;
    }

    public int getNumero() {
        return numero;
    }

    public String getCarneBib() {
        return carneBib;
    }

    public String getCodigoLibro() {
        return codigoLibro;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public LocalDate getFechaRealDevolucion() {
        return fechaRealDevolucion;
    }

    public LocalDate getFechaPrevistaDevolucion() {
        return fechaPrestamo.plusDays(DIAS_PLAZO);
    }

    public boolean estaDevuelto() {
        return fechaRealDevolucion != null;
    }

    public boolean estaAtrasado(LocalDate hoy) {
        Validar.noNulo(hoy, "la fecha de comparación");
        return !estaDevuelto() && hoy.isAfter(getFechaPrevistaDevolucion());
    }

    public EstadoPrestamo getEstado(LocalDate hoy) {
        if (estaDevuelto()) {
            return EstadoPrestamo.DEVUELTO;
        }
        return estaAtrasado(hoy) ? EstadoPrestamo.ATRASADO : EstadoPrestamo.ACTIVO;
    }

    public long diasAtraso(LocalDate hoy) {
        if (!estaAtrasado(hoy)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(getFechaPrevistaDevolucion(), hoy);
    }

    public boolean provocaSuspension(LocalDate hoy) {
        return diasAtraso(hoy) > DIAS_PARA_SUSPENDER;
    }

    public void registrarDevolucion(LocalDate fecha) {
        Validar.noNulo(fecha, "la fecha de devolución");
        if (estaDevuelto()) {
            throw new ReglaNegocioException("El préstamo " + numero + " ya fue devuelto el "
                    + fechaRealDevolucion + ".");
        }
        if (fecha.isBefore(fechaPrestamo)) {
            throw new DatoInvalidoException("La fecha de devolución no puede ser anterior a la del préstamo ("
                    + fechaPrestamo + ").");
        }
        this.fechaRealDevolucion = fecha;
    }

    public String getTituloLibro() {
        return tituloLibro;
    }

    public void setTituloLibro(String tituloLibro) {
        this.tituloLibro = tituloLibro;
    }

    public String getNombreLector() {
        return nombreLector;
    }

    public void setNombreLector(String nombreLector) {
        this.nombreLector = nombreLector;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Prestamo otro && numero == otro.numero);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numero);
    }

    @Override
    public String toString() {
        return "[" + numero + " | " + carneBib + "]";
    }
}
