package datos;

import excepciones.AccesoDatosException;
import excepciones.DatoInvalidoException;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class InstaladorBD {
    public static final String CARPETA_SCRIPTS = "/sql/";
    public static final String[] SCRIPTS = {"01_creacion.sql", "02_datos_prueba.sql"};
    public static final String[] TABLAS = {"libro", "lector", "prestamo", "usuario"};

    private static final Pattern URL = Pattern.compile("jdbc:postgresql://([^:/?]+)(?::(\\d+))?/([^?]+).*");
    private static final Pattern NOMBRE_BASE = Pattern.compile("[a-z_][a-z0-9_]{0,62}");

    private final String servidor;
    private final int puerto;
    private final String base;
    private final String usuario;
    private final String contrasena;

    public InstaladorBD(String servidor, String puerto, String base, String usuario, String contrasena) {
        if (servidor == null || servidor.isBlank()) {
            throw new DatoInvalidoException("Escriba el servidor de PostgreSQL (por ejemplo, 127.0.0.1).");
        }
        this.servidor = servidor.trim();
        this.puerto = leerPuerto(puerto);
        String nombre = base == null ? "" : base.trim();
        if (!NOMBRE_BASE.matcher(nombre).matches()) {
            throw new DatoInvalidoException("El nombre de la base solo puede tener letras minúsculas, números y _ "
                    + "(por ejemplo, biblioteca_municipal).");
        }
        this.base = nombre;
        if (usuario == null || usuario.isBlank()) {
            throw new DatoInvalidoException("Escriba el usuario de PostgreSQL (por ejemplo, postgres).");
        }
        this.usuario = usuario.trim();
        this.contrasena = contrasena == null ? "" : contrasena;
    }

    private static int leerPuerto(String texto) {
        try {
            int valor = Integer.parseInt(texto == null ? "" : texto.trim());
            if (valor >= 1 && valor <= 65535) {
                return valor;
            }
        } catch (NumberFormatException e) {
            throw new DatoInvalidoException("El puerto debe ser un número entre 1 y 65535 (normalmente 5432).");
        }
        throw new DatoInvalidoException("El puerto debe ser un número entre 1 y 65535 (normalmente 5432).");
    }

    public static InstaladorBD porDefecto() {
        return new InstaladorBD("127.0.0.1", "5432", "biblioteca_municipal", "postgres", "");
    }

    public static InstaladorBD desde(ConexionBD conexion) {
        Matcher m = URL.matcher(conexion.getUrl());
        String usuario = conexion.getUsuario().isBlank() ? "postgres" : conexion.getUsuario();
        try {
            if (m.matches()) {
                return new InstaladorBD(m.group(1), m.group(2) == null ? "5432" : m.group(2), m.group(3),
                        usuario, conexion.getContrasena());
            }
        } catch (DatoInvalidoException e) {
            return porDefecto();
        }
        return new InstaladorBD("127.0.0.1", "5432", "biblioteca_municipal", usuario, conexion.getContrasena());
    }

    public String getServidor() {
        return servidor;
    }

    public int getPuerto() {
        return puerto;
    }

    public String getBase() {
        return base;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public String url() {
        return url(base);
    }

    private String url(String nombreBase) {
        return "jdbc:postgresql://" + servidor + ":" + puerto + "/" + nombreBase;
    }

    public ConexionBD conexion() {
        return new ConexionBD(url(), usuario, contrasena);
    }

    public void verificar() {
        verificarTablas(conexion());
    }

    public static void verificarTablas(ConexionBD conexion) {
        try (Connection cn = conexion.abrir();
             PreparedStatement ps = cn.prepareStatement("SELECT to_regclass(?) IS NOT NULL")) {
            for (String tabla : TABLAS) {
                ps.setString(1, "public." + tabla);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getBoolean(1)) {
                        throw new AccesoDatosException("La base de datos existe, pero le falta la tabla «" + tabla
                                + "». Pulse «Crear la base y cargar los datos de ejemplo» para crear las tablas.");
                    }
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo revisar las tablas de la base de datos (" + e.getMessage()
                    + ").", e);
        }
    }

    public boolean crearBase() {
        ConexionBD administracion = new ConexionBD(url("postgres"), usuario, contrasena);
        try (Connection cn = administracion.abrir()) {
            try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
                ps.setString(1, base);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }
            try (Statement st = cn.createStatement()) {
                st.execute("CREATE DATABASE " + base + " WITH ENCODING 'UTF8' TEMPLATE template0");
            }
            return true;
        } catch (SQLException e) {
            if ("42501".equals(e.getSQLState())) {
                throw new AccesoDatosException("El usuario «" + usuario + "» no tiene permiso para crear bases de "
                        + "datos. Use el usuario postgres o pida el permiso CREATEDB.", e);
            }
            throw new AccesoDatosException("No se pudo crear la base " + base + " (" + e.getMessage() + ").", e);
        }
    }

    public void cargarScripts(Consumer<String> avance) {
        String[] textos = new String[SCRIPTS.length];
        for (int i = 0; i < SCRIPTS.length; i++) {
            textos[i] = leerScript(SCRIPTS[i]);
        }
        try (Connection cn = conexion().abrir(); Statement st = cn.createStatement()) {
            for (int i = 0; i < SCRIPTS.length; i++) {
                if (avance != null) {
                    avance.accept(SCRIPTS[i]);
                }
                try {
                    st.execute(textos[i]);
                } catch (SQLException e) {
                    throw new AccesoDatosException("Falló el script " + SCRIPTS[i] + " (" + e.getMessage() + ").", e);
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo ejecutar los scripts (" + e.getMessage() + ").", e);
        }
    }

    public static String leerScript(String nombre) {
        try (InputStream in = InstaladorBD.class.getResourceAsStream(CARPETA_SCRIPTS + nombre)) {
            if (in == null) {
                throw new AccesoDatosException("No se encontró el script sql/" + nombre + " dentro del programa. "
                        + "Compile el proyecto con Maven para que se copien los scripts de la carpeta basedatos.");
            }
            String texto = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (!texto.isEmpty() && texto.charAt(0) == '﻿') {
                texto = texto.substring(1);
            }
            comprobarSinComandosPsql(nombre, texto);
            return texto;
        } catch (IOException e) {
            throw new AccesoDatosException("No se pudo leer el script sql/" + nombre + ".", e);
        }
    }

    public static void comprobarSinComandosPsql(String nombre, String texto) {
        String[] lineas = texto.split("\\R");
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i].stripLeading().startsWith("\\")) {
                throw new AccesoDatosException("El script " + nombre + " tiene un comando de psql en la línea "
                        + (i + 1) + " («" + lineas[i].strip() + "»); el programa solo ejecuta SQL normal.");
            }
        }
    }

    public Path guardar(Path archivo) {
        Properties p = new Properties();
        p.setProperty("db.url", url());
        p.setProperty("db.usuario", usuario);
        p.setProperty("db.contrasena", contrasena);
        try {
            Path carpeta = archivo.toAbsolutePath().getParent();
            if (carpeta != null) {
                Files.createDirectories(carpeta);
            }
            StringWriter escritor = new StringWriter();
            p.store(escritor, null);
            StringBuilder contenido = new StringBuilder();
            for (String linea : escritor.toString().split("\\R")) {
                if (!linea.startsWith("#") && !linea.isBlank()) {
                    contenido.append(linea).append(System.lineSeparator());
                }
            }
            Files.writeString(archivo, contenido.toString(), StandardCharsets.UTF_8);
            return archivo.toAbsolutePath();
        } catch (IOException e) {
            throw new AccesoDatosException("No se pudo guardar la configuración en " + archivo.toAbsolutePath()
                    + ".", e);
        }
    }
}
