package com.parqueadero.controller;

import com.parqueadero.model.Empleado;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.TurnoService;
import com.parqueadero.model.Turno;
import javafx.stage.Modality;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.scene.control.Alert;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.io.IOException;

public class OperarioController {

    @FXML private Button btnRegistrarEntrada;
    @FXML private Button btnRegistrarSalida;
    @FXML private Button btnCupos;
    @FXML private Button btnVehiculosDentro;
    @FXML private Button btnMensualidades;
    @FXML private Button btnCerrarSesion;
    @FXML private StackPane panelContenido;
    @FXML private Label lblBienvenida;
    @FXML private Label lblCuposDisponibles;
    @FXML private Label lblHoraActual;


    private AutenticacionService autenticacionService;
    private CupoService cupoService;
    private TurnoService turnoService;
    private Timeline relojTimeline;
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");


    @FXML
    public void initialize() {
        autenticacionService = AutenticacionService.getInstancia();
        cupoService = CupoService.getInstancia();
        turnoService = TurnoService.getInstancia();


        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null) {
            lblBienvenida.setText("Bienvenido, " + empleado.getNombre());
        }

        actualizarCuposDisponibles();
        iniciarReloj();


    }


    @FXML
    private void abrirRegistrarEntrada() {
        cargarVista("/com/parqueadero/view/entrada.fxml");
    }

    @FXML
    private void abrirRegistrarSalida() {
        cargarVista("/com/parqueadero/view/salida.fxml");
    }

    @FXML
    private void abrirCupos() {
        cargarVista("/com/parqueadero/view/cupos.fxml");
    }

    @FXML
    private void abrirVehiculosDentro() {
        cargarVista("/com/parqueadero/view/vehiculos_dentro.fxml");
    }

    @FXML
    private void abrirMensualidades() {
        cargarVista("/com/parqueadero/view/mensualidades_operario.fxml");
    }

    @FXML
    private void abrirUsuarioMensualidad() {
        cargarVista("/com/parqueadero/view/usuario_mensualidad.fxml");
    }

    @FXML
    private void abrirTurno() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/apertura_turno.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.initOwner(btnCerrarSesion.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Apertura de turno");
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void cerrarTurno() {
        try {
            Turno turno = turnoService.getTurnoActual();
            if (turno == null || !turno.estaAbierto()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Sin turno abierto");
                alert.setHeaderText(null);
                alert.setContentText("No hay un turno abierto para cerrar.");
                alert.showAndWait();
                return;
            }
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/cierre_turno.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.initOwner(btnCerrarSesion.getScene().getWindow());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Cierre de turno");
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void cerrarSesion() throws IOException {
        // Validar que no haya un turno abierto antes de cerrar sesión
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null) {
            // Verificar primero en memoria
            Turno turnoActual = turnoService.getTurnoActual();
            boolean tieneTurnoAbierto = false;

            if (turnoActual != null && turnoActual.estaAbierto()) {
                tieneTurnoAbierto = true;
            } else {
                // Si no hay en memoria, verificar en la base de datos
                com.parqueadero.dao.TurnoDAO turnoDAO = new com.parqueadero.dao.TurnoDAO();
                Turno turnoDB = turnoDAO.obtenerTurnoAbiertoPorEmpleado(empleado.getId());
                if (turnoDB != null && turnoDB.estaAbierto()) {
                    tieneTurnoAbierto = true;
                }
            }

            if (tieneTurnoAbierto) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Turno Abierto");
                alert.setHeaderText("No puede cerrar sesión con un turno abierto");
                alert.setContentText("Debe cerrar el turno antes de poder cerrar sesión. Por favor, cierre el turno desde el menú correspondiente.");
                alert.showAndWait();
                return;
            }
        }

        // Registrar logout antes de cerrar sesión
        com.parqueadero.service.AuditoriaService.getInstancia().registrarLogout();

        autenticacionService.cerrarSesion();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/login.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage) btnCerrarSesion.getScene().getWindow();
        stage.setScene(new Scene(root, 500, 400));
        stage.setTitle("Sistema de Parqueadero - Login");
        stage.show();
    }

    private void cargarVista(String rutaFXML) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(rutaFXML));
            Node vista = loader.load();
            panelContenido.getChildren().setAll(vista);
            actualizarCuposDisponibles();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void actualizarCuposDisponibles() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        int disponibles = cupoService.getCantidadDisponibles();
        int total = cupoService.getCantidadTotal();

        if (empleado != null && empleado.getParqueadero() != null) {
            Parqueadero parqueadero = empleado.getParqueadero();
            int cantidadCuposParqueadero = parqueadero.getCantidadCupos();
            String texto = String.format("Parqueadero: %s | Cupos: %d / %d (Total: %d)",
                    parqueadero.getNombre(),
                    disponibles,
                    total,
                    cantidadCuposParqueadero);
            lblCuposDisponibles.setText(texto);
        } else {
            lblCuposDisponibles.setText("Cupos disponibles: " + disponibles + " / " + total);
        }
    }

    private void iniciarReloj() {
        if (lblHoraActual == null) {
            return;
        }

        relojTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> {
                    LocalDateTime ahora = LocalDateTime.now();
                    lblHoraActual.setText("Fecha y hora: " + ahora.format(FORMATO_HORA));
                }),
                new KeyFrame(Duration.seconds(1))
        );
        relojTimeline.setCycleCount(Timeline.INDEFINITE);
        relojTimeline.play();
    }

}
