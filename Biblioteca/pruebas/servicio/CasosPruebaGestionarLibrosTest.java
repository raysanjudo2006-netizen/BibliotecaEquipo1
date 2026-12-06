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

@DisplayName("Casos de prueba funcionales del CU-01 Gestionar libros")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class CasosPruebaGestionarLibrosTest {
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

    static Libro paradiso(String codigo, String titulo, int anio, Categoria categoria) {
        return new Libro(codigo, titulo, "José Lezama Lima", anio, "Ediciones Unión", categoria, 2);
    }

    @Test
    @DisplayName("CP01.01 Insertar un libro con datos correctos")
    void cp01InsertarCorrecto() {
        servicio.registrarLibro(paradiso("LIT-300", "Paradiso", 1966, Categoria.LITERATURA));
        Libro guardado = servicio.buscarLibro("LIT-300");
        assertEquals("Paradiso", guardado.getTitulo());
        assertEquals(2, guardado.getEjemplaresDisponibles());
        assertTrue(guardado.isActivo());
        assertEquals(10, servicio.listarLibros().size());
    }

    @Test
    @DisplayName("CP01.02 Insertar con código de formato incorrecto")
    void cp02CodigoInvalido() {
        mensaje(DatoInvalidoException.class, "El código del libro «LIT300» no es válido",
                () -> paradiso("LIT300", "Paradiso", 1966, Categoria.LITERATURA));
    }

    @Test
    @DisplayName("CP01.03 Insertar con un código que ya existe")
    void cp03CodigoRepetido() {
        mensaje(DatoInvalidoException.class, "Ya existe un libro con el código LIT-112.",
                () -> servicio.registrarLibro(paradiso("LIT-112", "Paradiso", 1966, Categoria.LITERATURA)));
        assertEquals(9, servicio.listarLibros().size());
    }

    @Test
    @DisplayName("CP01.04 Insertar sin título")
    void cp04TituloVacio() {
        mensaje(DatoInvalidoException.class, "Escriba el título: no puede quedar vacío.",
                () -> paradiso("LIT-300", "  ", 1966, Categoria.LITERATURA));
    }

    @Test
    @DisplayName("CP01.05 Insertar con año de edición fuera de rango")
    void cp05AnioFueraDeRango() {
        mensaje(DatoInvalidoException.class, "El campo año de edición debe estar entre 1450 y 2100 (se escribió 1200).",
                () -> paradiso("LIT-300", "Paradiso", 1200, Categoria.LITERATURA));
    }

    @Test
    @DisplayName("CP01.06 Insertar sin categoría")
    void cp06SinCategoria() {
        mensaje(DatoInvalidoException.class, "Falta indicar la categoría.",
                () -> paradiso("LIT-300", "Paradiso", 1966, null));
    }

    @Test
    @DisplayName("CP01.07 Modificar la cantidad de ejemplares")
    void cp07ModificarCorrecto() {
        servicio.modificarLibro(new Libro("LIT-205", "El siglo de las luces", "Alejo Carpentier", 1962,
                "Letras Cubanas", Categoria.LITERATURA, 4));
        assertEquals(4, servicio.buscarLibro("LIT-205").getCantidadEjemplares());
    }

    @Test
    @DisplayName("CP01.08 Modificar dejando menos ejemplares que los prestados")
    void cp08ModificarMenosQuePrestados() {
        mensaje(ReglaNegocioException.class, "la cantidad no puede ser menor que 1",
                () -> servicio.modificarLibro(new Libro("LIT-112", "Cecilia Valdés", "Cirilo Villaverde", 1882,
                        "Letras Cubanas", Categoria.LITERATURA, 0)));
        assertEquals(3, servicio.buscarLibro("LIT-112").getCantidadEjemplares());
    }

    @Test
    @DisplayName("CP01.09 Consultar un libro que existe")
    void cp09ConsultarExistente() {
        Libro l = servicio.buscarLibro("LIT-112");
        assertEquals("Cecilia Valdés", l.getTitulo());
        assertEquals(2, l.getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("CP01.10 Consultar un libro que no existe")
    void cp10ConsultarInexistente() {
        mensaje(ElementoNoEncontradoException.class, "No existe ningún libro con el código LIT-999.",
                () -> servicio.buscarLibro("LIT-999"));
    }

    @Test
    @DisplayName("CP01.11 Dar de baja un libro sin ejemplares prestados")
    void cp11DarDeBaja() {
        servicio.darDeBajaLibro("LIT-205");
        assertFalse(servicio.buscarLibro("LIT-205").isActivo());
    }

    @Test
    @DisplayName("CP01.12 Dar de baja un libro con ejemplares prestados")
    void cp12DarDeBajaConPrestados() {
        mensaje(ReglaNegocioException.class,
                "No se puede dar de baja «Breve historia del tiempo»: tiene 1 ejemplar(es) prestado(s).",
                () -> servicio.darDeBajaLibro("CIE-041"));
        assertTrue(servicio.buscarLibro("CIE-041").isActivo());
    }

    @Test
    @DisplayName("CP01.13 Dar de baja un libro que ya estaba de baja")
    void cp13YaDeBaja() {
        servicio.darDeBajaLibro("LIT-205");
        mensaje(ReglaNegocioException.class, "El libro LIT-205 ya estaba dado de baja.",
                () -> servicio.darDeBajaLibro("LIT-205"));
    }
}
