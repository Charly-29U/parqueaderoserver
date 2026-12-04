package com.parqueadero.controller;

import com.parqueadero.dao.TurnoDAO;
import com.parqueadero.model.CierreCaja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Turno;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CierreCajaService;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class CorregirCierreController {

    private final TurnoDAO turnoDAO = new TurnoDAO();
    private final CierreCajaService cierreCajaService = CierreCajaService.getInstancia();

    @FXML
    private TextField txtMontoCorregido;

    @FXML
    private TextArea txtObservaciones;

    private Turno turnoRechazado;
    private CierreCaja cierreRechazado;

    @FXML
    public void initialize() {
        cargarTurnoRechazado();
    }

    private void cargarTurnoRechazado() {
        Empleado emp = AutenticacionService.getInstancia().getEmpleadoActual();
        if (emp == null) {
            mostrarError("No hay empleado autenticado.");
            cerrarVentana();
            return;
        }

        turnoRechazado = turnoDAO.obtenerTurnoRechazadoPorEmpleado(emp.getId());

        if (turnoRechazado == null) {
            mostrarError("No existe un cierre rechazado para corregir.");
            cerrarVentana();
            return;
        }

        // Obtener el registro de cierre asociado a ese turno
        cierreRechazado = cierreCajaService.obtenerPorTurno(turnoRechazado.getId());
        if (cierreRechazado == null || cierreRechazado.getEstadoAprobacion() == null
                || !cierreRechazado.getEstadoAprobacion().equalsIgnoreCase("Rechazado")) {
            mostrarError("Solo se puede corregir un cierre RECHAZADO.");
            cerrarVentana();
        }
    }

    @FXML
    private void guardarCorreccion() {
        if (cierreRechazado == null) {
            mostrarError("No hay un cierre rechazado para corregir.");
            return;
        }

        try {
            double monto = Double.parseDouble(txtMontoCorregido.getText());
            String obs = txtObservaciones.getText();

            try {
                cierreCajaService.corregirCierre(cierreRechazado.getId(), monto, obs);
            } catch (IllegalStateException e) {
                // Mensaje coherente con la validación del servicio
                mostrarError(e.getMessage());
                return;
            }

            mostrarInfo("Corrección enviada correctamente.");
            cerrarVentana();

        } catch (NumberFormatException e) {
            mostrarError("Monto inválido.");
        }
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtMontoCorregido.getScene().getWindow();
        stage.close();
    }

    private void mostrarError(String mensaje) {
        new Alert(Alert.AlertType.ERROR, mensaje).showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        new Alert(Alert.AlertType.INFORMATION, mensaje).showAndWait();
    }
}
