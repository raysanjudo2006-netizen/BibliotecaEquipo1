package modelo;

import excepciones.DatoInvalidoException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Validar {
    public static final Pattern FORMATO_CODIGO_LIBRO = Pattern.compile("^[A-Z]{3}-[0-9]{3}$");
    public static final Pattern FORMATO_CARNE_BIB = Pattern.compile("^L-[0-9]{4}$");
    public static final Pattern FORMATO_CARNE_ID = Pattern.compile("^[0-9]{11}$");
    public static final Pattern FORMATO_TELEFONO = Pattern.compile("^[0-9]{8}$");
    public static final Pattern FORMATO_USUARIO = Pattern.compile("^[a-z0-9_.]{3,30}$");
    public static final Pattern FORMATO_HASH = Pattern.compile("^[0-9a-f]{64}$");

    private Validar() {
    }

    public static <T> T noNulo(T valor, String campo) {
        if (valor == null) {
            throw new DatoInvalidoException("Falta indicar " + campo + ".");
        }
        return valor;
    }

    public static String texto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new DatoInvalidoException("Escriba " + campo + ": no puede quedar vacío.");
        }
        String limpio = valor.trim().replaceAll("\\s+", " ");
        if (limpio.length() > maximo) {
            throw new DatoInvalidoException("El campo " + campo + " admite como máximo "
                    + maximo + " caracteres (tiene " + limpio.length() + ").");
        }
        return limpio;
    }

    public static int rango(int valor, int minimo, int maximo, String campo) {
        if (valor < minimo || valor > maximo) {
            throw new DatoInvalidoException("El campo " + campo + " debe estar entre "
                    + minimo + " y " + maximo + " (se escribió " + valor + ").");
        }
        return valor;
    }

    public static int entero(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatoInvalidoException("Escriba " + campo + ": no puede quedar vacío.");
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new DatoInvalidoException("El campo " + campo
                    + " debe ser un número entero (se escribió «" + valor.trim() + "»).", e);
        }
    }

    public static String normalizarClave(String valor) {
        if (valor == null) {
            return null;
        }
        return valor.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    public static String codigoLibro(String valor) {
        String codigo = normalizarClave(valor);
        if (codigo == null || codigo.isEmpty()) {
            throw new DatoInvalidoException("Escriba el código del libro (por ejemplo, LIT-112).");
        }
        if (!FORMATO_CODIGO_LIBRO.matcher(codigo).matches()) {
            throw new DatoInvalidoException("El código del libro «" + valor.trim()
                    + "» no es válido: deben ser tres letras, un guion y tres dígitos (por ejemplo, LIT-112).");
        }
        return codigo;
    }

    public static String carneBiblioteca(String valor) {
        String carne = normalizarClave(valor);
        if (carne == null || carne.isEmpty()) {
            throw new DatoInvalidoException("Escriba el carné de la biblioteca (por ejemplo, L-0045).");
        }
        if (!FORMATO_CARNE_BIB.matcher(carne).matches()) {
            throw new DatoInvalidoException("El carné de la biblioteca «" + valor.trim()
                    + "» no es válido: debe ser L, un guion y cuatro dígitos (por ejemplo, L-0045).");
        }
        return carne;
    }

    public static String carneIdentidad(String valor) {
        String carne = normalizarClave(valor);
        if (carne == null || carne.isEmpty()) {
            throw new DatoInvalidoException("Escriba el carné de identidad (11 dígitos, por ejemplo, 01020367890).");
        }
        if (!FORMATO_CARNE_ID.matcher(carne).matches()) {
            throw new DatoInvalidoException("El carné de identidad «" + valor.trim()
                    + "» no es válido: deben ser 11 dígitos (por ejemplo, 01020367890).");
        }
        return carne;
    }

    public static String telefonoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String telefono = valor.replaceAll("[\\s-]+", "");
        if (!FORMATO_TELEFONO.matcher(telefono).matches()) {
            throw new DatoInvalidoException("El teléfono «" + valor.trim()
                    + "» no es válido: deben ser 8 dígitos (por ejemplo, 48792207), o déjelo vacío.");
        }
        return telefono;
    }

    public static String nombreUsuario(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new DatoInvalidoException("Escriba el nombre de usuario.");
        }
        String usuario = valor.trim().toLowerCase(Locale.ROOT);
        if (!FORMATO_USUARIO.matcher(usuario).matches()) {
            throw new DatoInvalidoException("El nombre de usuario «" + valor.trim()
                    + "» no es válido: use de 3 a 30 letras minúsculas, dígitos, punto o guion bajo (por ejemplo, bibliotecaria).");
        }
        return usuario;
    }

    public static int numeroPrestamo(int numero) {
        if (numero <= 0) {
            throw new DatoInvalidoException("El número de préstamo debe ser un entero positivo (por ejemplo, 318).");
        }
        return numero;
    }
}
