package servicio;

import estructuras.ListaPrestamos;
import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;
import excepciones.ElementoNoEncontradoException;
import excepciones.ReglaNegocioException;
import modelo.Categoria;
import modelo.EstadoLector;
import modelo.Lector;
import modelo.Libro;
import modelo.Prestamo;
import modelo.Rol;
import modelo.Usuario;
import modelo.Validar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Casos de prueba funcionales del CU-02 Gestionar lectores")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaGestionarLectoresTest {
    DatosEnMemoria datos;
    BibliotecaServicio servicio;

    @BeforeEach
    void preparar() {
        datos = DatosEnMemoria.ejemploDelEnunciado();
        servicio = datos.servicio();
    }

    static void mensaje(Class<? extends RuntimeException> tipo, String esperado, Executable accion) {
        RuntimeException e = assertThrows(tipo, accion);
        assertTrue(e.getMessage().contains(esperado), "Mensaje recibido: " + e.getMessage());
    }

    static String numeros(ListaPrestamos lista) {
        Prestamo[] arreglo = lista.aArreglo();
        int[] r = new int[arreglo.length];
        for (int i = 0; i < arreglo.length; i++) {
            r[i] = arreglo[i].getNumero();
        }
        return Arrays.toString(r);
    }

    static Lector ana(String carne, String carneId, String nombre, String telefono) {
        return new Lector(carne, carneId, nombre, "Pérez Gómez", "Calle Martí 12, Pinar del Río", telefono,
                DatosEnMemoria.HOY, EstadoLector.ACTIVO);
    }

    @Test
    @DisplayName("CP02.01 Inscribir un lector con datos correctos")
    void cp01InscribirCorrecto() {
        servicio.registrarLector(ana("L-0090", "03051267891", "Ana", "48792207"));
        Lector l = servicio.buscarLector("L-0090");
        assertEquals("Ana Pérez Gómez", l.getNombreCompleto());
        assertEquals(EstadoLector.ACTIVO, l.getEstado());
        assertEquals(7, servicio.listarLectores().size());
    }

    @Test
    @DisplayName("CP02.02 Inscribir con carné de la biblioteca incorrecto")
    void cp02CarneInvalido() {
        mensaje(DatoInvalidoException.class, "El carné de la biblioteca «0090» no es válido",
                () -> ana("0090", "03051267891", "Ana", "48792207"));
    }

    @Test
    @DisplayName("CP02.03 Inscribir con un carné que ya existe")
    void cp03CarneRepetido() {
        mensaje(DatoInvalidoException.class, "Ya existe un lector con el carné L-0045.",
                () -> servicio.registrarLector(ana("L-0045", "03051267891", "Ana", "48792207")));
    }

    @Test
    @DisplayName("CP02.04 Inscribir con carné de identidad incorrecto")
    void cp04CarneIdInvalido() {
        mensaje(DatoInvalidoException.class, "El carné de identidad «123» no es válido: deben ser 11 dígitos",
                () -> ana("L-0090", "123", "Ana", "48792207"));
    }

    @Test
    @DisplayName("CP02.05 Inscribir con un carné de identidad de otro lector")
    void cp05CarneIdRepetido() {
        mensaje(DatoInvalidoException.class,
                "El carné de identidad 01020367890 ya pertenece al lector L-0045 (Daniela Fernández Cruz).",
                () -> servicio.registrarLector(ana("L-0090", "01020367890", "Ana", "48792207")));
    }

    @Test
    @DisplayName("CP02.06 Inscribir con teléfono incorrecto")
    void cp06TelefonoInvalido() {
        mensaje(DatoInvalidoException.class, "El teléfono «123» no es válido: deben ser 8 dígitos",
                () -> ana("L-0090", "03051267891", "Ana", "123"));
    }

    @Test
    @DisplayName("CP02.07 Inscribir sin nombre")
    void cp07NombreVacio() {
        mensaje(DatoInvalidoException.class, "Escriba el nombre: no puede quedar vacío.",
                () -> ana("L-0090", "03051267891", " ", "48792207"));
    }

    @Test
    @DisplayName("CP02.08 Modificar la dirección de un lector")
    void cp08Modificar() {
        servicio.modificarLector(new Lector("L-0058", "95090212345", "Yoandry", "López Suárez",
                "Calle Real 5, Viñales", "48790011", DatosEnMemoria.HOY.minusDays(400), EstadoLector.ACTIVO));
        assertEquals("Calle Real 5, Viñales", servicio.buscarLector("L-0058").getDireccion());
    }

    @Test
    @DisplayName("CP02.09 Consultar un lector que existe")
    void cp09ConsultarExistente() {
        assertEquals("Daniela Fernández Cruz", servicio.buscarLector("L-0045").getNombreCompleto());
    }

    @Test
    @DisplayName("CP02.10 Consultar un lector que no existe")
    void cp10ConsultarInexistente() {
        mensaje(ElementoNoEncontradoException.class, "No existe ningún lector con el carné L-9999.",
                () -> servicio.buscarLector("L-9999"));
    }

    @Test
    @DisplayName("CP02.11 Suspender a un lector activo")
    void cp11Suspender() {
        servicio.suspenderLector("L-0058");
        assertEquals(EstadoLector.SUSPENDIDO, servicio.buscarLector("L-0058").getEstado());
    }

    @Test
    @DisplayName("CP02.12 Suspender a un lector que ya está suspendido")
    void cp12YaSuspendido() {
        mensaje(ReglaNegocioException.class, "El lector L-0072 ya está suspendido.",
                () -> servicio.suspenderLector("L-0072"));
    }

    @Test
    @DisplayName("CP02.13 Reactivar a un lector suspendido sin atrasos")
    void cp13Reactivar() {
        servicio.suspenderLector("L-0058");
        servicio.reactivarLector("L-0058");
        assertEquals(EstadoLector.ACTIVO, servicio.buscarLector("L-0058").getEstado());
    }

    @Test
    @DisplayName("CP02.14 Reactivar a un lector con un préstamo de más de 30 días de atraso")
    void cp14ReactivarConAtraso() {
        mensaje(ReglaNegocioException.class, "lleva 35 días de atraso. Debe devolverlo primero.",
                () -> servicio.reactivarLector("L-0072"));
        assertEquals(EstadoLector.SUSPENDIDO, servicio.buscarLector("L-0072").getEstado());
    }

    @Test
    @DisplayName("CP02.15 Reactivar a un lector que ya está activo")
    void cp15YaActivo() {
        mensaje(ReglaNegocioException.class, "El lector L-0045 ya está activo.",
                () -> servicio.reactivarLector("L-0045"));
    }

    @Test
    @DisplayName("CP02.16 Ver el historial de préstamos de un lector")
    void cp16Historial() {
        assertEquals(2, servicio.historialDeLector("L-0045").size());
    }
}
