package modelo;

import java.time.LocalDate;
import java.util.Objects;

public class Lector {
    private final String carneBib;
    private String carneId;
    private String nombre;
    private String apellidos;
    private String direccion;
    private String telefono;
    private LocalDate fechaInscripcion;
    private EstadoLector estado;

    public Lector(String carneBib, String carneId, String nombre, String apellidos,
                  String direccion, String telefono, LocalDate fechaInscripcion,
                  EstadoLector estado) {
        this.carneBib = Validar.carneBiblioteca(carneBib);
        setCarneId(carneId);
        setNombre(nombre);
        setApellidos(apellidos);
        setDireccion(direccion);
        setTelefono(telefono);
        setFechaInscripcion(fechaInscripcion);
        setEstado(estado);
    }

    public String getCarneBib() {
        return carneBib;
    }

    public String getCarneId() {
        return carneId;
    }

    public void setCarneId(String carneId) {
        this.carneId = Validar.carneIdentidad(carneId);
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = Validar.texto(nombre, "el nombre", 50);
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = Validar.texto(apellidos, "los apellidos", 80);
    }

    public String getNombreCompleto() {
        return nombre + " " + apellidos;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = Validar.texto(direccion, "la dirección", 150);
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = Validar.telefonoOpcional(telefono);
    }

    public LocalDate getFechaInscripcion() {
        return fechaInscripcion;
    }

    public void setFechaInscripcion(LocalDate fechaInscripcion) {
        this.fechaInscripcion = Validar.noNulo(fechaInscripcion, "la fecha de inscripción");
    }

    public EstadoLector getEstado() {
        return estado;
    }

    public void setEstado(EstadoLector estado) {
        this.estado = Validar.noNulo(estado, "el estado del lector");
    }

    public boolean estaActivo() {
        return estado == EstadoLector.ACTIVO;
    }

    public void suspender() {
        this.estado = EstadoLector.SUSPENDIDO;
    }

    public void reactivar() {
        this.estado = EstadoLector.ACTIVO;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Lector otro && carneBib.equals(otro.carneBib));
    }

    @Override
    public int hashCode() {
        return Objects.hash(carneBib);
    }

    @Override
    public String toString() {
        return carneBib + " — " + getNombreCompleto();
    }
}
