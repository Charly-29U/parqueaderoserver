package com.parqueadero.controller;

import com.parqueadero.dao.EmpleadoDAO;
import com.parqueadero.dao.ParqueaderoDAO;
import com.parqueadero.dao.RolDAO;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.model.Rol;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class UsuariosController implements Initializable {
    
    @FXML private TableView<Empleado> tablaEmpleados;
    @FXML private TableColumn<Empleado, String> colNombre;
    @FXML private TableColumn<Empleado, String> colUsuario;
    @FXML private TableColumn<Empleado, String> colRol;
    @FXML private TableColumn<Empleado, String> colParqueadero;
    @FXML private TextField txtNombre;
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtContrasena;
    @FXML private ComboBox<Rol> cmbRol;
    @FXML private ComboBox<Parqueadero> cmbParqueadero;
    @FXML private Button btnCrear;
    @FXML private Button btnActualizar;
    @FXML private Button btnEliminar;
    
    private EmpleadoDAO empleadoDAO;
    private RolDAO rolDAO;
    private ParqueaderoDAO parqueaderoDAO;
    private ObservableList<Empleado> empleados;
    private Empleado empleadoSeleccionado;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        empleadoDAO = new EmpleadoDAO();
        rolDAO = new RolDAO();
        parqueaderoDAO = new ParqueaderoDAO();
        
        configurarTabla();
        cargarRoles();
        cargarParqueaderos();
        cargarEmpleados();
        
        tablaEmpleados.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                empleadoSeleccionado = newSelection;
                if (newSelection != null) {
                    cargarDatosEmpleado(newSelection);
                }
            }
        );
    }
    
    private void configurarTabla() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
        colRol.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().getRol().getNombre())
        );
        colParqueadero.setCellValueFactory(cellData -> {
            Parqueadero p = cellData.getValue().getParqueadero();
            return new javafx.beans.property.SimpleStringProperty(
                p != null ? p.getNombre() : "Sin asignar"
            );
        });
    }
    
    private void cargarRoles() {
        List<Rol> roles = rolDAO.obtenerTodos();
        cmbRol.getItems().addAll(roles);
    }

    private void cargarParqueaderos() {
        List<Parqueadero> parqueaderos = parqueaderoDAO.obtenerTodosActivos();
        cmbParqueadero.getItems().add(null); // Opción "Sin asignar"
        cmbParqueadero.getItems().addAll(parqueaderos);
    }
    
    private void cargarEmpleados() {
        List<Empleado> lista = empleadoDAO.obtenerTodos();
        empleados = FXCollections.observableArrayList(lista);
        tablaEmpleados.setItems(empleados);
    }
    
    private void cargarDatosEmpleado(Empleado empleado) {
        txtNombre.setText(empleado.getNombre());
        txtUsuario.setText(empleado.getUsuario());
        txtContrasena.clear();
        cmbRol.setValue(empleado.getRol());
        cmbParqueadero.setValue(empleado.getParqueadero());
        btnCrear.setDisable(true);
        btnActualizar.setDisable(false);
        btnEliminar.setDisable(false);
    }
    
    @FXML
    private void crearEmpleado() {
        if (validarCampos()) {
            return;
        }
        
        if (empleadoDAO.existeUsuario(txtUsuario.getText().trim())) {
            mostrarError("El usuario ya existe");
            return;
        }
        
        Empleado empleado = new Empleado();
        empleado.setNombre(txtNombre.getText().trim());
        empleado.setUsuario(txtUsuario.getText().trim());
        empleado.setContrasena(txtContrasena.getText().trim());
        empleado.setRol(cmbRol.getValue());
        empleado.setParqueadero(cmbParqueadero.getValue());
        
        if (empleadoDAO.crear(empleado)) {
            mostrarInfo("Empleado creado exitosamente");
            limpiarFormulario();
            cargarEmpleados();
        } else {
            mostrarError("Error al crear el empleado");
        }
    }
    
    @FXML
    private void actualizarEmpleado() {
        if (empleadoSeleccionado == null) {
            mostrarError("Seleccione un empleado");
            return;
        }
        
        if (validarCampos()) {
            return;
        }
        
        empleadoSeleccionado.setNombre(txtNombre.getText().trim());
        empleadoSeleccionado.setUsuario(txtUsuario.getText().trim());
        if (!txtContrasena.getText().trim().isEmpty()) {
            empleadoSeleccionado.setContrasena(txtContrasena.getText().trim());
        }
        empleadoSeleccionado.setRol(cmbRol.getValue());
        empleadoSeleccionado.setParqueadero(cmbParqueadero.getValue());
        
        if (empleadoDAO.actualizar(empleadoSeleccionado)) {
            mostrarInfo("Empleado actualizado exitosamente");
            limpiarFormulario();
            cargarEmpleados();
        } else {
            mostrarError("Error al actualizar el empleado");
        }
    }
    
    @FXML
    private void eliminarEmpleado() {
        if (empleadoSeleccionado == null) {
            mostrarError("Seleccione un empleado");
            return;
        }
        
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Está seguro de eliminar este empleado?");
        confirmacion.setContentText("Esta acción no se puede deshacer");
        
        confirmacion.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (empleadoDAO.eliminar(empleadoSeleccionado.getId())) {
                    mostrarInfo("Empleado eliminado exitosamente");
                    limpiarFormulario();
                    cargarEmpleados();
                } else {
                    mostrarError("Error al eliminar el empleado");
                }
            }
        });
    }
    
    @FXML
    private void nuevoEmpleado() {
        limpiarFormulario();
    }
    
    private boolean validarCampos() {
        if (txtNombre.getText().trim().isEmpty() ||
            txtUsuario.getText().trim().isEmpty() ||
            cmbRol.getValue() == null) {
            mostrarError("Complete todos los campos");
            return true;
        }
        
        if (empleadoSeleccionado == null && txtContrasena.getText().trim().isEmpty()) {
            mostrarError("La contraseña es obligatoria para nuevos empleados");
            return true;
        }
        
        return false;
    }
    
    private void limpiarFormulario() {
        txtNombre.clear();
        txtUsuario.clear();
        txtContrasena.clear();
        cmbRol.setValue(null);
        cmbParqueadero.setValue(null);
        empleadoSeleccionado = null;
        tablaEmpleados.getSelectionModel().clearSelection();
        btnCrear.setDisable(false);
        btnActualizar.setDisable(true);
        btnEliminar.setDisable(true);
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
