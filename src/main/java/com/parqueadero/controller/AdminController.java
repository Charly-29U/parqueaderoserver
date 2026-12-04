package com.parqueadero.controller;

import java.io.IOException;

import com.parqueadero.model.Empleado;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.ReporteService;
import com.parqueadero.service.AuditoriaService;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class AdminController {

    @FXML private Button btnEmpleados;
    @FXML private Button btnUsuarios;
    @FXML private Button btnTarifas;
    @FXML private Button btnReportes;
    @FXML private Button btnCupos;
    @FXML private Button btnCajas;
    @FXML private Button btnConfiguracion;
    @FXML private Button btnParqueaderos;
    @FXML private Button btnCerrarSesion;
    @FXML private StackPane panelContenido;
    @FXML private Label lblBienvenida;
    @FXML private Label lblCuposDisponibles;

    private AutenticacionService autenticacionService;
    private CupoService cupoService;
    private ReporteService reporteService;
    private AuditoriaService auditoriaService;

    @FXML
    public void initialize() {
        autenticacionService = AutenticacionService.getInstancia();
        cupoService = CupoService.getInstancia();
        reporteService = ReporteService.getInstancia();
        auditoriaService = AuditoriaService.getInstancia();
        
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null) {
            lblBienvenida.setText("Bienvenido, " + empleado.getNombre() + " (Administrador)");
        }
        
        actualizarCuposDisponibles();
    }

    @FXML
    private void abrirEmpleados() {
        cargarVista("/com/parqueadero/view/empleados.fxml");
    }

    @FXML
    private void abrirUsuarios() {
        cargarVista("/com/parqueadero/view/usuario.fxml");
    }

    @FXML
    private void abrirMensualidades() {
        cargarVista("/com/parqueadero/view/mensualidades_admin.fxml");
    }

    @FXML
    private void abrirTarifas() {
        cargarVista("/com/parqueadero/view/tarifas.fxml");
    }

    @FXML
    private void abrirReportes() {
        cargarVista("/com/parqueadero/view/reportes.fxml");
    }

    @FXML
    private void abrirCupos() {
        cargarVista("/com/parqueadero/view/cupos.fxml");
    }

    @FXML
    private void abrirCajas() {
        cargarVista("/com/parqueadero/view/cajas.fxml");
    }

    @FXML
    private void abrirConfiguracion() {
        cargarVista("/com/parqueadero/view/configuracion.fxml");
    }

    @FXML
    private void abrirParqueaderos() {
        cargarVista("/com/parqueadero/view/parqueaderos.fxml");
    }

    @FXML
    private void abrirCierresCaja() {
        cargarVista("/com/parqueadero/view/cierres_caja_admin.fxml");
    }

    @FXML
    private void abrirAuditoria() {
        cargarVista("/com/parqueadero/view/auditoria.fxml");
    }

@FXML
    private void cerrarSesion() throws IOException {
        // Registrar logout antes de cerrar sesión
        auditoriaService.registrarLogout();
        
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
        int disponibles = cupoService.getCantidadDisponibles();
        int total = cupoService.getCantidadTotal();
        lblCuposDisponibles.setText("Cupos disponibles: " + disponibles + " / " + total);
    }
}
