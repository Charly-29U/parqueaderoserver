package com.parqueadero.controller;

import com.parqueadero.model.Cupo;
import com.parqueadero.model.Empleado;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CupoService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.ButtonBar;
import javafx.scene.layout.GridPane;

import java.net.URL;
import java.util.ResourceBundle;

public class CuposController implements Initializable {

    @FXML private GridPane gridCupos;
    @FXML private Label lblDisponibles;
    @FXML private Label lblOcupados;
    @FXML private Label lblReservados;
    @FXML private Label lblMantenimientos;
    @FXML private Label lblTotal;
    @FXML private Label lblParqueadero;

    private CupoService cupoService;
    private AutenticacionService autenticacionService;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cupoService = CupoService.getInstancia();
        autenticacionService = AutenticacionService.getInstancia();
        cargarCupos();
    }

    private void cargarCupos() {
        gridCupos.getChildren().clear();

        int disponibles = 0;
        int ocupados = 0;
        int reservados = 0;
        int mantenimientos = 0;
        int total = 0;

        // Mostrar información del parqueadero
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null && empleado.getParqueadero() != null) {
            lblParqueadero.setText("Parqueadero: " + empleado.getParqueadero().getNombre() + 
                " (Cupos: " + empleado.getParqueadero().getCantidadCupos() + ")");
        } else {
            lblParqueadero.setText("Parqueadero: Todos");
        }

        // El servicio ya filtra automáticamente según el rol
        java.util.List<Cupo> cupos = cupoService.obtenerTodos();
        
        if (cupos.isEmpty()) {
            Label lblSinCupos = new Label("No hay cupos disponibles para este parqueadero");
            lblSinCupos.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");
            gridCupos.add(lblSinCupos, 0, 0);
        } else {
            for (Cupo cupo : cupos) {
                total++;
                Button btnCupo = new Button(cupo.getCodigo());
                btnCupo.setPrefSize(110, 80);
                btnCupo.setMinSize(110, 80);
                btnCupo.setMaxSize(110,80);;

                // Estilo según estado
                switch (cupo.getEstado()) {
                    case Libre:
                        btnCupo.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white;");
                        disponibles++;
                        break;
                    case Ocupado:
                        btnCupo.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                        ocupados++;
                        break;
                    case Reservado:
                        btnCupo.setStyle("-fx-background-color: #f39c12; -fx-text-fill: white;");
                        reservados++;
                        break;
                    case Mantenimiento:
                        btnCupo.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white;");
                        mantenimientos++;
                        break;
                }

                btnCupo.setOnAction(e -> mostrarInfoCupo(cupo));

                // Calcular posición en grid (4 columnas)
                int col = (total - 1) % 5;
                int row = (total - 1) / 5;
                gridCupos.add(btnCupo, col, row);
            }
        }

        lblDisponibles.setText("Disponibles: " + disponibles);
        lblOcupados.setText("Ocupados: " + ocupados);
        lblReservados.setText("Reservados: " + reservados);
        lblMantenimientos.setText("Mantenimientos: " + mantenimientos);
        lblTotal.setText("Total: " + total);
    }

    private void mostrarInfoCupo(Cupo cupo) {
        // Si es admin, mostrar opciones para cambiar estado
        if (autenticacionService.esAdmin()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Gestión de Cupo");
            alert.setHeaderText("Cupo: " + cupo.getCodigo());
            
            String estadoActual = cupo.getEstado().toString();
            String contenido = "Estado actual: " + estadoActual + "\n" +
                    "Parqueadero: " + (cupo.getParqueadero() != null ? cupo.getParqueadero().getNombre() : "Sin asignar") + "\n\n";
            
            if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
                contenido += "¿Desea quitar el cupo de mantenimiento?";
                alert.setContentText(contenido);
                
                ButtonType btnQuitarMantenimiento = new ButtonType("Quitar Mantenimiento");
                ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
                alert.getButtonTypes().setAll(btnQuitarMantenimiento, btnCancelar);
                
                alert.showAndWait().ifPresent(buttonType -> {
                    if (buttonType == btnQuitarMantenimiento) {
                        quitarMantenimiento(cupo);
                    }
                });
            } else {
                contenido += "¿Desea marcar este cupo como en mantenimiento?";
                alert.setContentText(contenido);
                
                ButtonType btnMantenimiento = new ButtonType("Marcar Mantenimiento");
                ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
                alert.getButtonTypes().setAll(btnMantenimiento, btnCancelar);
                
                alert.showAndWait().ifPresent(buttonType -> {
                    if (buttonType == btnMantenimiento) {
                        marcarMantenimiento(cupo);
                    }
                });
            }
        } else {
            // Operario solo ve información
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Información del Cupo");
            alert.setHeaderText("Cupo: " + cupo.getCodigo());
            alert.setContentText("Estado: " + cupo.getEstado() + "\n" +
                    "Disponible: " + (cupo.isDisponible() ? "Sí" : "No") + "\n" +
                    "Parqueadero: " + (cupo.getParqueadero() != null ? cupo.getParqueadero().getNombre() : "Sin asignar"));
            alert.showAndWait();
        }
    }

    private void marcarMantenimiento(Cupo cupo) {
        // Validar que el cupo no esté ocupado
        if (cupo.getEstado() == Cupo.Estado.Ocupado) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Advertencia");
            alert.setHeaderText("Cupo Ocupado");
            alert.setContentText("No se puede marcar como mantenimiento un cupo que está ocupado. " +
                    "Primero debe liberar el cupo.");
            alert.showAndWait();
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Mantenimiento");
        confirmacion.setHeaderText("Marcar cupo como Mantenimiento");
        confirmacion.setContentText("¿Está seguro de marcar el cupo " + cupo.getCodigo() + 
                " como en mantenimiento?\n\nEste cupo no podrá ser usado hasta que se quite el mantenimiento.");
        
        confirmacion.showAndWait().ifPresent(buttonType -> {
            if (buttonType == ButtonType.OK) {
                boolean exito = cupoService.marcarMantenimiento(cupo.getId());
                if (exito) {
                    Alert exitoAlert = new Alert(Alert.AlertType.INFORMATION);
                    exitoAlert.setTitle("Éxito");
                    exitoAlert.setHeaderText("Cupo marcado como Mantenimiento");
                    exitoAlert.setContentText("El cupo " + cupo.getCodigo() + " ha sido marcado como en mantenimiento.");
                    exitoAlert.showAndWait();
                    cargarCupos(); // Recargar la vista
                } else {
                    Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                    errorAlert.setTitle("Error");
                    errorAlert.setHeaderText("Error al marcar cupo");
                    errorAlert.setContentText("No se pudo marcar el cupo como en mantenimiento.");
                    errorAlert.showAndWait();
                }
            }
        });
    }

    private void quitarMantenimiento(Cupo cupo) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Acción");
        confirmacion.setHeaderText("Quitar Mantenimiento");
        confirmacion.setContentText("¿Está seguro de quitar el mantenimiento del cupo " + cupo.getCodigo() + "?\n\n" +
                "El cupo volverá a estar disponible para uso.");
        
        confirmacion.showAndWait().ifPresent(buttonType -> {
            if (buttonType == ButtonType.OK) {
                // Liberar el cupo (cambiar a Libre)
                cupo.setEstado(Cupo.Estado.Libre);
                cupo.setDisponible(true);
                boolean exito = cupoService.actualizar(cupo);
                
                if (exito) {
                    Alert exitoAlert = new Alert(Alert.AlertType.INFORMATION);
                    exitoAlert.setTitle("Éxito");
                    exitoAlert.setHeaderText("Mantenimiento removido");
                    exitoAlert.setContentText("El cupo " + cupo.getCodigo() + " ya no está en mantenimiento.");
                    exitoAlert.showAndWait();
                    cargarCupos(); // Recargar la vista
                } else {
                    Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                    errorAlert.setTitle("Error");
                    errorAlert.setHeaderText("Error al quitar mantenimiento");
                    errorAlert.setContentText("No se pudo quitar el mantenimiento del cupo.");
                    errorAlert.showAndWait();
                }
            }
        });
    }
}