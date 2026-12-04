package com.parqueadero.controller;

import com.parqueadero.dao.ParqueaderoDAO;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.service.AuditoriaService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class ParqueaderosController implements Initializable {
    
    @FXML private TableView<Parqueadero> tablaParqueaderos;
    @FXML private TableColumn<Parqueadero, String> colNombre;
    @FXML private TableColumn<Parqueadero, String> colDireccion;
    @FXML private TableColumn<Parqueadero, String> colCiudad;
    @FXML private TableColumn<Parqueadero, Boolean> colActivo;
    @FXML private TextField txtNombre;
    @FXML private TextField txtDireccion;
    @FXML private TextField txtCiudad;
    @FXML private TextField txtCantidadCupos;
    @FXML private CheckBox chkActivo;
    @FXML private Button btnCrear;
    @FXML private Button btnActualizar;

    
    private ParqueaderoDAO parqueaderoDAO;
    private ObservableList<Parqueadero> parqueaderos;
    private Parqueadero parqueaderoSeleccionado;
    private AuditoriaService auditoriaService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        parqueaderoDAO = new ParqueaderoDAO();
        auditoriaService = AuditoriaService.getInstancia();
        
        configurarTabla();
        cargarParqueaderos();
        
        tablaParqueaderos.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                parqueaderoSeleccionado = newSelection;
                if (newSelection != null) {
                    cargarDatosParqueadero(newSelection);
                }
            }
        );
        
        chkActivo.setSelected(true); // Por defecto activo
        btnActualizar.setDisable(true);
    }
    
    private void configurarTabla() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colDireccion.setCellValueFactory(new PropertyValueFactory<>("direccion"));
        colCiudad.setCellValueFactory(new PropertyValueFactory<>("ciudad"));
        colActivo.setCellValueFactory(new PropertyValueFactory<>("activo"));
    }
    
    private void cargarParqueaderos() {
        List<Parqueadero> lista = parqueaderoDAO.obtenerTodos();
        parqueaderos = FXCollections.observableArrayList(lista);
        tablaParqueaderos.setItems(parqueaderos);
    }
    
    private void cargarDatosParqueadero(Parqueadero parqueadero) {
        txtNombre.setText(parqueadero.getNombre());
        txtDireccion.setText(parqueadero.getDireccion() != null ? parqueadero.getDireccion() : "");
        txtCiudad.setText(parqueadero.getCiudad() != null ? parqueadero.getCiudad() : "");
        txtCantidadCupos.setText(String.valueOf(parqueadero.getCantidadCupos()));
        chkActivo.setSelected(parqueadero.isActivo());
        btnCrear.setDisable(true);
        btnActualizar.setDisable(false);

    }
    
    @FXML
    private void crearParqueadero() {
        if (validarCampos()) {
            return;
        }
        
        int cantidadCupos;
        try {
            cantidadCupos = Integer.parseInt(txtCantidadCupos.getText().trim());
            if (cantidadCupos < 0) {
                mostrarError("La cantidad de cupos debe ser un número positivo");
                return;
            }
        } catch (NumberFormatException e) {
            mostrarError("La cantidad de cupos debe ser un número válido");
            return;
        }
        
        Parqueadero parqueadero = new Parqueadero();
        parqueadero.setNombre(txtNombre.getText().trim());
        parqueadero.setDireccion(txtDireccion.getText().trim());
        parqueadero.setCiudad(txtCiudad.getText().trim());
        parqueadero.setActivo(chkActivo.isSelected());
        parqueadero.setCantidadCupos(cantidadCupos);
        
        if (parqueaderoDAO.crear(parqueadero)) {
            // Registrar auditoría
            String datos = String.format("Nombre: %s, Dirección: %s, Ciudad: %s, Activo: %s, Cupos: %d", 
                parqueadero.getNombre(), parqueadero.getDireccion(), 
                parqueadero.getCiudad(), parqueadero.isActivo(), parqueadero.getCantidadCupos());
            auditoriaService.registrarEvento(
                "PARQUEADERO_CREADO",
                "PARQUEADEROS",
                "CREAR",
                String.format("Parqueadero creado: %s", parqueadero.getNombre()),
                "PARQUEADERO", parqueadero.getId(), null, datos
            );
            
            mostrarInfo("Parqueadero creado exitosamente");
            limpiarFormulario();
            cargarParqueaderos();
        } else {
            mostrarError("Error al crear el parqueadero");
        }
    }
    
    @FXML
    private void actualizarParqueadero() {
        if (parqueaderoSeleccionado == null) {
            mostrarError("Seleccione un parqueadero para actualizar");
            return;
        }
        
        if (validarCampos()) {
            return;
        }
        
        int cantidadCupos;
        try {
            cantidadCupos = Integer.parseInt(txtCantidadCupos.getText().trim());
            if (cantidadCupos < 0) {
                mostrarError("La cantidad de cupos debe ser un número positivo");
                return;
            }
        } catch (NumberFormatException e) {
            mostrarError("La cantidad de cupos debe ser un número válido");
            return;
        }
        
        // Obtener datos anteriores para auditoría
        String datosAnteriores = String.format("Nombre: %s, Dirección: %s, Ciudad: %s, Activo: %s, Cupos: %d", 
            parqueaderoSeleccionado.getNombre(), 
            parqueaderoSeleccionado.getDireccion() != null ? parqueaderoSeleccionado.getDireccion() : "N/A",
            parqueaderoSeleccionado.getCiudad() != null ? parqueaderoSeleccionado.getCiudad() : "N/A",
            parqueaderoSeleccionado.isActivo(),
            parqueaderoSeleccionado.getCantidadCupos());
        
        parqueaderoSeleccionado.setNombre(txtNombre.getText().trim());
        parqueaderoSeleccionado.setDireccion(txtDireccion.getText().trim());
        parqueaderoSeleccionado.setCiudad(txtCiudad.getText().trim());
        parqueaderoSeleccionado.setActivo(chkActivo.isSelected());
        parqueaderoSeleccionado.setCantidadCupos(cantidadCupos);
        
        if (parqueaderoDAO.actualizar(parqueaderoSeleccionado)) {
            // Registrar auditoría
            String datosNuevos = String.format("Nombre: %s, Dirección: %s, Ciudad: %s, Activo: %s, Cupos: %d", 
                parqueaderoSeleccionado.getNombre(), 
                parqueaderoSeleccionado.getDireccion() != null ? parqueaderoSeleccionado.getDireccion() : "N/A",
                parqueaderoSeleccionado.getCiudad() != null ? parqueaderoSeleccionado.getCiudad() : "N/A",
                parqueaderoSeleccionado.isActivo(),
                parqueaderoSeleccionado.getCantidadCupos());
            auditoriaService.registrarEvento(
                "PARQUEADERO_MODIFICADO",
                "PARQUEADEROS",
                "MODIFICAR",
                String.format("Parqueadero actualizado: %s", parqueaderoSeleccionado.getNombre()),
                "PARQUEADERO", parqueaderoSeleccionado.getId(), datosAnteriores, datosNuevos
            );
            
            mostrarInfo("Parqueadero actualizado exitosamente");
            limpiarFormulario();
            cargarParqueaderos();
        } else {
            mostrarError("Error al actualizar el parqueadero");
        }
    }
    
    @FXML
    private void limpiarFormulario() {
        txtNombre.clear();
        txtDireccion.clear();
        txtCiudad.clear();
        txtCantidadCupos.clear();
        chkActivo.setSelected(true);
        parqueaderoSeleccionado = null;
        tablaParqueaderos.getSelectionModel().clearSelection();
        btnCrear.setDisable(false);
        btnActualizar.setDisable(true);
    }
    
    private boolean validarCampos() {
        if (txtNombre.getText().trim().isEmpty()) {
            mostrarError("El nombre es obligatorio");
            return true;
        }
        return false;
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

