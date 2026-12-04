package com.parqueadero.controller;

import com.parqueadero.dao.CajaDAO;
import com.parqueadero.dao.TurnoDAO;
import com.parqueadero.model.Caja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Turno;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.TurnoService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class AperturaTurnoController {

    @FXML
    private Label lblCajaAsignada;
    @FXML
    private TextField txtCajaAsignada;
    @FXML
    private TextField txtMontoInicial;
    @FXML
    private Label lblMensaje;
    @FXML
    private Button btnCorregirCierre;
    @FXML
    private Button btnAbrirTurno;

    private Caja cajaAsignada;
    TurnoDAO turnoDAO = new TurnoDAO();
    CajaDAO cajaDAO = new CajaDAO();
    private final TurnoService turnoService = TurnoService.getInstancia();
    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();

    @FXML
    public void initialize() {
        verificarTurnoRechazado();
        cargarCajaAsignada();
    }

    private void cargarCajaAsignada() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado == null) {
            mostrarError("No hay empleado autenticado.");
            cerrarVentana();
            return;
        }

        // Validar que el empleado sea operario
        if (empleado.getRol() == null || !"operario".equalsIgnoreCase(empleado.getRol().getNombre())) {
            mostrarError("Esta funcionalidad es solo para operarios.");
            cerrarVentana();
            return;
        }

        // Obtener la caja del parqueadero del empleado (una caja por parqueadero)
        if (empleado.getParqueadero() != null && empleado.getParqueadero().getId() > 0) {
            cajaAsignada = cajaDAO.obtenerCajaPorParqueadero(empleado.getParqueadero().getId());
            
            if (cajaAsignada == null) {
                // No existe caja para este parqueadero (debería crearse automáticamente)
                lblMensaje.setText("No se encontró caja para su parqueadero. Contacte al administrador.");
                lblMensaje.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                txtCajaAsignada.setText("Sin caja asignada");
                txtCajaAsignada.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;");
                btnAbrirTurno.setDisable(true);
            } else {
                // Mostrar la caja del parqueadero
                txtCajaAsignada.setText(cajaAsignada.getNombre() + " (" + empleado.getParqueadero().getNombre() + ")");
                txtCajaAsignada.setEditable(false);
                txtCajaAsignada.setStyle("-fx-background-color: #e8f5e9; -fx-text-fill: #2e7d32;");
                lblMensaje.setText("Caja del parqueadero asignada correctamente. Puede proceder a abrir el turno.");
                lblMensaje.setStyle("-fx-text-fill: green;");
                btnAbrirTurno.setDisable(false);
            }
        } else {
            // El operario no tiene parqueadero asignado
            lblMensaje.setText("No tiene un parqueadero asignado. Contacte al administrador.");
            lblMensaje.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            txtCajaAsignada.setText("Sin parqueadero asignado");
            txtCajaAsignada.setStyle("-fx-background-color: #ffebee; -fx-text-fill: #c62828;");
            btnAbrirTurno.setDisable(true);
        }
    }

    @FXML
    private void abrirTurno() {
        lblMensaje.setText("");
        
        // Validar que tenga caja asignada
        if (cajaAsignada == null) {
            lblMensaje.setText("No tiene una caja asignada. Contacte al administrador.");
            lblMensaje.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            return;
        }

        // Validar monto inicial
        String montoStr = txtMontoInicial.getText() != null ? txtMontoInicial.getText().trim().replace(",", ".") : "";
        if (montoStr.isEmpty()) {
            lblMensaje.setText("Ingrese el monto inicial de caja.");
            lblMensaje.setStyle("-fx-text-fill: red;");
            return;
        }
        
        double montoInicial;
        try {
            montoInicial = Double.parseDouble(montoStr);
            if (montoInicial < 0) {
                lblMensaje.setText("El monto inicial no puede ser negativo.");
                lblMensaje.setStyle("-fx-text-fill: red;");
                return;
            }
        } catch (NumberFormatException e) {
            lblMensaje.setText("Monto inicial inválido. Use solo números.");
            lblMensaje.setStyle("-fx-text-fill: red;");
            return;
        }

        try {
            Empleado empleado = autenticacionService.getEmpleadoActual();
            turnoService.abrirTurno(empleado, cajaAsignada, montoInicial);
            mostrarInfo("Turno abierto exitosamente.");
            cerrarVentana();
        } catch (Exception e) {
            lblMensaje.setText("Error: " + e.getMessage());
            lblMensaje.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
        }
    }

    private void verificarTurnoRechazado() {
        Empleado empleado = AutenticacionService.getInstancia().getEmpleadoActual();
        Turno rechazado = turnoDAO.obtenerTurnoRechazadoPorEmpleado(empleado.getId());

        if (rechazado != null) {
            btnCorregirCierre.setVisible(true);
        }
    }

    @FXML
    private void abrirCorreccionCierre() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/corregir_cierre.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Corregir Cierre Rechazado");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir la ventana de corrección de cierre.");
        }
    }

    @FXML
    private void cancelar() {
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtCajaAsignada.getScene().getWindow();
        stage.close();
    }
    
    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
    
    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Información");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
