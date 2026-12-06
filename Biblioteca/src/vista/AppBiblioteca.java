package vista;

import datos.ConexionBD;
import datos.InstaladorBD;
import datos.LectorDAOPostgres;
import datos.LibroDAOPostgres;
import datos.PrestamoDAOPostgres;
import datos.ReporteDAOPostgres;
import datos.UsuarioDAOPostgres;
import modelo.Usuario;
import servicio.AutenticacionServicio;
import servicio.BibliotecaServicio;
import servicio.ReporteServicio;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.time.Clock;

public class AppBiblioteca extends Application {
    private Stage ventana;
    private AutenticacionServicio autenticacion;
    private BibliotecaServicio biblioteca;
    private ReporteServicio reportes;

    public static void main(String[] args) {
        launch(AppBiblioteca.class, args);
    }

    public static String hojaEstilos() {
        return AppBiblioteca.class.getResource("/estilos.css").toExternalForm();
    }

    @Override
    public void start(Stage escenario) {
        this.ventana = escenario;
        escenario.setTitle("Biblioteca Municipal — Sistema de préstamos");
        escenario.setMinWidth(1000);
        escenario.setMinHeight(640);

        ConexionBD conexion = conectar();
        if (conexion == null) {
            Platform.exit();
            return;
        }
        Clock reloj = Clock.systemDefaultZone();
        autenticacion = new AutenticacionServicio(new UsuarioDAOPostgres(conexion));
        biblioteca = new BibliotecaServicio(new LibroDAOPostgres(conexion), new LectorDAOPostgres(conexion),
                new PrestamoDAOPostgres(conexion), reloj);
        reportes = new ReporteServicio(new ReporteDAOPostgres(conexion), reloj);
        mostrarLogin();
        escenario.show();
    }

    private ConexionBD conectar() {
        ConexionBD conexion = null;
        String motivo;
        try {
            conexion = ConexionBD.desdeConfiguracion();
            InstaladorBD.verificarTablas(conexion);
            return conexion;
        } catch (RuntimeException e) {
            motivo = Dialogos.mensajeDe(e);
        }
        InstaladorBD datos = conexion == null ? InstaladorBD.porDefecto() : InstaladorBD.desde(conexion);
        return new ConfigurarConexionVista(motivo, datos).mostrar().orElse(null);
    }

    private void mostrarLogin() {
        autenticacion.cerrarSesion();
        ventana.setScene(new LoginVista(autenticacion, this::entrar).getEscena());
        Dialogos.setVentana(ventana);
    }

    private void entrar(Usuario usuario) {
        Dialogos.ejecutar(() -> biblioteca.iniciar()).ifPresent(suspendidos -> {
            VentanaPrincipal principal = new VentanaPrincipal(usuario, biblioteca, reportes, suspendidos,
                    this::mostrarLogin);
            ventana.setScene(principal.getEscena());
            ventana.setMaximized(true);
        });
    }
}
