package com.parqueadero.controller;

import com.parqueadero.model.CierreCaja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Turno;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CierreCajaService;
import com.parqueadero.service.TurnoService;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

public class CierreTurnoController {

    @FXML
    private Label lblOperario;
    @FXML
    private Label lblCaja;
    @FXML
    private Label lblInicio;
    @FXML
    private Label lblMontoInicial;
    @FXML
    private Label lblMontoEsperado;
    @FXML
    private TextField txtMontoContado;
    @FXML
    private TextArea txtObservaciones;
    @FXML
    private Label lblMensaje;

    private final TurnoService turnoService = TurnoService.getInstancia();
    private final CierreCajaService cierreService = CierreCajaService.getInstancia();
    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();

    private Turno turno;

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {
        turno = turnoService.getTurnoActual();
        if (turno == null) {
            lblMensaje.setText("No hay turno abierto para cerrar.");
            return;
        }
        Empleado emp = autenticacionService.getEmpleadoActual();
        lblOperario.setText(emp != null ? emp.getNombre() : ("ID: " + turno.getEmpleadoId()));
        lblCaja.setText("Caja ID: " + turno.getCajaId());
        lblInicio.setText(turno.getFechaInicio() != null ? turno.getFechaInicio().format(FORMATO) : "-");
        lblMontoInicial.setText(String.format("$ %.2f", turno.getMontoInicial()));

        double esperado = turnoService.calcularMontoEsperadoTurnoActual();
        lblMontoEsperado.setText(String.format("$ %.2f", esperado));
    }

    @FXML
    private void registrarCierre() {
        lblMensaje.setText("");
        if (turno == null) {
            lblMensaje.setText("No hay turno abierto.");
            return;
        }

        double montoEsperado;
        try {
            String textoEsperado = lblMontoEsperado.getText().replace("$", "").trim();
            montoEsperado = Double.parseDouble(textoEsperado.replace(" ", ""));
        } catch (Exception e) {
            montoEsperado = turnoService.calcularMontoEsperadoTurnoActual();
        }

        String montoStr = txtMontoContado.getText() != null ? txtMontoContado.getText().trim().replace(",", ".") : "";
        if (montoStr.isEmpty()) {
            lblMensaje.setText("Ingrese el monto contado.");
            return;
        }
        double montoContado;
        try {
            montoContado = Double.parseDouble(montoStr);
        } catch (NumberFormatException e) {
            lblMensaje.setText("Monto contado inválido.");
            return;
        }

        String obs = txtObservaciones.getText() != null ? txtObservaciones.getText().trim() : "";

        try {
            // Registrar cierre
            CierreCaja cierre = cierreService.registrarCierreTurno(turno.getId(), montoEsperado, montoContado, obs);
            // Actualizar turno a Pendiente Cierre
            turnoService.marcarTurnoPendienteCierre(montoContado);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Cierre registrado");
            alert.setHeaderText(null);
            alert.setContentText("Cierre registrado con ID: " + cierre.getId() + "\nDiferencia: " + cierre.getDiferencia());
            alert.showAndWait();

            cerrarVentana();
        } catch (Exception e) {
            lblMensaje.setText(e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void cancelar() {
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) lblOperario.getScene().getWindow();
        stage.close();
    }
}
