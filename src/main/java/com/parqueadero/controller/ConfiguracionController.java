package com.parqueadero.controller;

import com.parqueadero.model.Empleado;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.TicketConfigService;
import com.parqueadero.service.AuditoriaService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ConfiguracionController {

    @FXML
    private Label lblUsuarioActual;

    @FXML
    private Label lblRolUsuario;

    @FXML
    private Label lblUltimoAcceso;

    @FXML
    private Label lblNombreParqueadero;

    @FXML
    private Label lblNombreSistema;

    @FXML
    private Label lblVersionSistema;

    @FXML
    private Label lblCorreoSoporte;

    @FXML
    private Button btnCerrarSesionConfig;

    // --- Controles de ajustes de ticket ---
    @FXML
    private TextArea txtMensajePie;

    @FXML
    private TextArea txtMensajeLegal;

    @FXML
    private CheckBox chkMostrarLogo;

    // Preview del ticket
    @FXML
    private StackPane ticketPreviewContainer;

    @FXML
    private VBox ticketPreview;

    @FXML
    private Label lblPreviewHeader;

    @FXML
    private Label lblPreviewCodigo;

    @FXML
    private Label lblPreviewPlaca;

    @FXML
    private Label lblPreviewFecha;

    @FXML
    private Label lblPreviewCupo;

    @FXML
    private Label lblPreviewPie;

    @FXML
    private Label lblPreviewLegal;

    @FXML
    private HBox boxPreviewQr;

    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();
    private final TicketConfigService ticketConfigService = TicketConfigService.getInstancia();
    private final AuditoriaService auditoriaService = AuditoriaService.getInstancia();

    @FXML
    public void initialize() {
        // Datos del usuario autenticado
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null) {
            lblUsuarioActual.setText(empleado.getNombre());
            if (empleado.getRol() != null && empleado.getRol().getNombre() != null) {
                lblRolUsuario.setText(empleado.getRol().getNombre());
            } else {
                lblRolUsuario.setText("Sin rol");
            }
        } else {
            lblUsuarioActual.setText("—");
            lblRolUsuario.setText("—");
        }

        // Último acceso (por ahora se muestra la fecha/hora de carga de la vista)
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        lblUltimoAcceso.setText(LocalDateTime.now().format(formatter));

        // Textos por defecto del sistema
        if (lblNombreParqueadero != null && (lblNombreParqueadero.getText() == null || lblNombreParqueadero.getText().isEmpty())) {
            lblNombreParqueadero.setText("Server CMS");
        }
        if (lblNombreSistema != null && (lblNombreSistema.getText() == null || lblNombreSistema.getText().isEmpty())) {
            lblNombreSistema.setText("Sistema de Parqueadero - Server CMS");
        }
        if (lblVersionSistema != null && (lblVersionSistema.getText() == null || lblVersionSistema.getText().isEmpty())) {
            lblVersionSistema.setText("v1.0.0");
        }
        if (lblCorreoSoporte != null && (lblCorreoSoporte.getText() == null || lblCorreoSoporte.getText().isEmpty())) {
            lblCorreoSoporte.setText("servercms0@gmail.com");
        }

        // --- Inicializar sección de ajustes de ticket ---
        if (txtMensajePie != null) {
            txtMensajePie.setText(ticketConfigService.getMensajePie());
            txtMensajePie.textProperty().addListener((obs, oldV, newV) -> {
                ticketConfigService.setMensajePie(newV);
                actualizarPreviewTicket();
                // Registrar auditoría
                auditoriaService.registrarConfiguracion(
                    "MODIFICAR MENSAJE PIE",
                    String.format("Mensaje de pie de ticket modificado"),
                    oldV != null ? oldV : "N/A",
                    newV != null ? newV : "N/A"
                );
            });
        }

        if (txtMensajeLegal != null) {
            txtMensajeLegal.setText(ticketConfigService.getMensajeLegal());
            txtMensajeLegal.textProperty().addListener((obs, oldV, newV) -> {
                ticketConfigService.setMensajeLegal(newV);
                actualizarPreviewTicket();
                // Registrar auditoría
                auditoriaService.registrarConfiguracion(
                    "MODIFICAR MENSAJE LEGAL",
                    String.format("Mensaje legal de ticket modificado"),
                    oldV != null ? oldV : "N/A",
                    newV != null ? newV : "N/A"
                );
            });
        }

        if (chkMostrarLogo != null) {
            chkMostrarLogo.setSelected(ticketConfigService.isMostrarLogo());
            chkMostrarLogo.selectedProperty().addListener((obs, oldV, newV) -> {
                ticketConfigService.setMostrarLogo(newV);
                // Registrar auditoría
                auditoriaService.registrarConfiguracion(
                    "MODIFICAR MOSTRAR LOGO",
                    String.format("Configuración de mostrar logo modificada"),
                    String.valueOf(oldV),
                    String.valueOf(newV)
                );
            });
        }

        // Ajuste inicial de la tarjeta 3D
        if (ticketPreviewContainer != null) {
            aplicarHover(false);
        }

        actualizarPreviewTicket();
    }

    private void actualizarPreviewTicket() {
        if (lblPreviewPie != null) {
            lblPreviewPie.setText(ticketConfigService.getMensajePie());
        }
        if (lblPreviewLegal != null) {
            lblPreviewLegal.setText(ticketConfigService.getMensajeLegal());
        }
        // QR siempre visible en la vista previa (no se desactiva desde config)
        if (boxPreviewQr != null) {
            boxPreviewQr.setVisible(true);
            boxPreviewQr.setManaged(true);
        }
    }

    // ----- Efecto "3D" interactivo -----

    @FXML
    private void onTicketHoverEnter() {
        aplicarHover(true);
    }

    @FXML
    private void onTicketHoverExit() {
        aplicarHover(false);
    }

    private void aplicarHover(boolean hover) {
        if (ticketPreviewContainer == null) return;

        if (hover) {
            ticketPreviewContainer.setRotate(0);
            ticketPreviewContainer.setScaleX(1.0);
            ticketPreviewContainer.setScaleY(1.0);
            ticketPreviewContainer.setTranslateY(0);
        } else {
            ticketPreviewContainer.setRotate(0);
            ticketPreviewContainer.setScaleX(1.0);
            ticketPreviewContainer.setScaleY(1.0);
            ticketPreviewContainer.setTranslateY(0);
        }
    }

    @FXML
    private void cerrarSesion() throws IOException {
        // Registrar logout antes de cerrar sesión
        com.parqueadero.service.AuditoriaService.getInstancia().registrarLogout();
        
        // Limpia la sesión actual
        autenticacionService.cerrarSesion();

        // Redirige a la pantalla de login
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/login.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage) btnCerrarSesionConfig.getScene().getWindow();
        stage.setScene(new Scene(root, 500, 400));
        stage.setTitle("Sistema de Parqueadero - Login");
        stage.setResizable(false);
        stage.show();
    }
}
