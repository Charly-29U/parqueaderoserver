package com.parqueadero.controller;

import com.parqueadero.model.Empleado;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.AuditoriaService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class LoginController {

    // ============================
    //  ELEMENTOS DEL FXML
    // ============================
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblMensaje;
    @FXML private AnchorPane rootPane;

    @FXML private MediaView videoBackground;  // MediaView del video de fondo
    @FXML private ImageView logoImage;        // Logo

    // ============================
    //  SERVICIOS
    // ============================
    private AutenticacionService autenticacionService;
    private AuditoriaService auditoriaService;

    // ============================
    //  INICIALIZACIÓN
    // ============================
    @FXML
    public void initialize() {
        autenticacionService = AutenticacionService.getInstancia();
        auditoriaService = AuditoriaService.getInstancia();

        // Cargar video cuando la UI esté lista
        Platform.runLater(this::cargarVideoFondo);
    }

    // ============================
    //  VIDEO DE FONDO
    // ============================
    private void cargarVideoFondo() {
        try {
            URL videoPath = getClass().getResource("/com/parqueadero/view/videos/fondo.mp4");

            if (videoPath == null) {
                System.err.println("❌ No se encontró el video fondo.mp4");
                return;
            }

            Media media = new Media(videoPath.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);

            videoBackground.setMediaPlayer(mediaPlayer);

            // Ajustar el video al tamaño de la ventana
            videoBackground.fitWidthProperty().bind(rootPane.widthProperty());
            videoBackground.fitHeightProperty().bind(rootPane.heightProperty());
            videoBackground.setPreserveRatio(false);

            // Configuraciones del video
            mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            mediaPlayer.setAutoPlay(true);
            mediaPlayer.setMute(true);

        } catch (Exception e) {
            System.err.println("❌ Error al cargar video: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ============================
    //  ACCIÓN DEL BOTÓN LOGIN
    // ============================
    @FXML
    private void handleLogin() {

        String usuario = txtUsuario.getText().trim();
        String password = txtPassword.getText().trim();

        if (usuario.isEmpty() || password.isEmpty()) {
            mostrarError("Por favor ingrese usuario y contraseña.");
            return;
        }

        Empleado empleado = autenticacionService.autenticar(usuario, password);

        if (empleado == null) {
            auditoriaService.registrarLogin(false,
                    "Intento fallido para usuario: " + usuario);
            mostrarError("Usuario o contraseña incorrectos.");
            return;
        }

        // Registro de auditoría
        auditoriaService.registrarLogin(true,
                String.format(
                        "Usuario %s (%s) inició sesión como %s",
                        empleado.getUsuario(),
                        empleado.getNombre(),
                        empleado.getRol().getNombre()
                ));

        // Cerrar login
        Stage stage = (Stage) txtUsuario.getScene().getWindow();
        stage.close();

        // Abrir ventana correspondiente al rol
        abrirVentanaPorRol(empleado);
    }

    // ============================
    //  ABRIR VENTANA SEGÚN ROL
    // ============================
    private void abrirVentanaPorRol(Empleado empleado) {

        String rol = empleado.getRol().getNombre().toLowerCase();

        switch (rol) {
            case "admin":
                abrirVentana("/com/parqueadero/view/admin.fxml", "Panel Administrador");
                break;

            case "operario":
                abrirVentana("/com/parqueadero/view/operario.fxml", "Panel Operario");
                break;

            default:
                mostrarError("Rol no reconocido: " + rol);
        }
    }

    // ============================
    //  ABRIR FXML
    // ============================
    private void abrirVentana(String rutaFXML, String titulo) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(rutaFXML));
            Scene scene = new Scene(loader.load(), 1200, 800);

            Stage stage = new Stage();
            stage.setTitle(titulo);
            stage.setScene(scene);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            mostrarError("Error al abrir ventana: " + titulo);
        }
    }

    // ============================
    //  MENSAJES EN PANTALLA
    // ============================
    private void mostrarError(String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.setStyle("-fx-text-fill: red;");
    }
}
