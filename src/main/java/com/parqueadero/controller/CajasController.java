package com.parqueadero.controller;

import com.parqueadero.dao.CajaDAO;
import com.parqueadero.dao.EmpleadoDAO;
import com.parqueadero.dao.ParqueaderoDAO;
import com.parqueadero.model.Caja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Parqueadero;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class CajasController implements Initializable {

    @FXML private TableView<Caja> tablaCajas;
    @FXML private TableColumn<Caja, String> colNombre;
    @FXML private TableColumn<Caja, String> colParqueadero;
    @FXML private TableColumn<Caja, String> colEstado;
    @FXML private TextField txtNombre;
    @FXML private CheckBox chkActiva;
    @FXML private Label lblParqueadero;
    @FXML private Button btnActualizar;
    @FXML private Button btnEliminar;

    @FXML private TableView<Empleado> tablaOperarios;
    @FXML private TableColumn<Empleado, String> colOperarioNombre;
    @FXML private TableColumn<Empleado, String> colOperarioUsuario;
    @FXML private ComboBox<Empleado> cmbOperarios;
    @FXML private Button btnAsignarCaja;
    @FXML private Button btnDesasignarCaja;

    private CajaDAO cajaDAO;
    private EmpleadoDAO empleadoDAO;
    private ParqueaderoDAO parqueaderoDAO;
    private ObservableList<Caja> cajas;
    private ObservableList<Empleado> operarios;
    private Caja cajaSeleccionada;
    private Empleado operarioSeleccionado;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cajaDAO = new CajaDAO();
        empleadoDAO = new EmpleadoDAO();
        parqueaderoDAO = new ParqueaderoDAO();

        configurarTablas();
        cargarCajas();

        tablaCajas.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSelection, newSelection) -> {
                    cajaSeleccionada = newSelection;
                    if (newSelection != null) {
                        cargarDatosCaja(newSelection);
                        cargarOperariosAsignados(newSelection.getId());
                        // 🔹 Cada vez que cambio de caja, recargo operarios disponibles
                        cargarOperarios();
                    } else {
                        // Si no hay selección, limpiar formulario para permitir crear nueva caja
                        limpiarFormulario();
                    }
                }
        );

        tablaOperarios.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSelection, newSelection) -> {
                    operarioSeleccionado = newSelection;
                    btnDesasignarCaja.setDisable(newSelection == null);
                }
        );

        // Asegurar que el formulario esté limpio al inicializar
        limpiarFormulario();
    }

    private void configurarTablas() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colParqueadero.setCellValueFactory(cellData -> {
            Caja caja = cellData.getValue();
            if (caja != null && caja.getParqueadero() != null) {
                return new javafx.beans.property.SimpleStringProperty(caja.getParqueadero().getNombre());
            }
            return new javafx.beans.property.SimpleStringProperty("N/A");
        });
        colEstado.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().isActiva() ? "Activa" : "Inactiva"
                )
        );

        colOperarioNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colOperarioUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
    }

    private void cargarCajas() {
        List<Caja> lista = cajaDAO.obtenerTodas().stream()
                .filter(c -> c != null && !esCajaReservada(c))
                .collect(Collectors.toList());
        cajas = FXCollections.observableArrayList(lista);
        tablaCajas.setItems(cajas);
        cargarOperarios(); // al inicio no habrá cajaSeleccionada, el método lo maneja
    }

    /**
     * 🔹 Ahora este método:
     *  - Solo carga operarios del MISMO parqueadero que la caja seleccionada
     *  - Solo carga operarios con rol "operario"
     *  - Solo carga operarios que no tengan caja asignada
     */
    private void cargarOperarios() {
        // Si no hay caja seleccionada o la caja no tiene parqueadero asociado,
        // no hay operarios disponibles para asignar desde aquí.
        if (cajaSeleccionada == null || cajaSeleccionada.getParqueadero() == null) {
            operarios = FXCollections.observableArrayList();
            cmbOperarios.setItems(operarios);
            cmbOperarios.setDisable(true);
            btnAsignarCaja.setDisable(true);
            return;
        }

        int parqueaderoId = cajaSeleccionada.getParqueadero().getId();

        List<Empleado> todos = empleadoDAO.obtenerTodos();
        // Filtrar:
        //  - Solo operarios
        //  - Que pertenezcan al mismo parqueadero que la caja seleccionada
        //  - Que no tengan ya una caja asignada
        List<Empleado> operariosList = todos.stream()
                .filter(e -> e.getRol() != null && "operario".equalsIgnoreCase(e.getRol().getNombre()))
                .filter(e -> e.getParqueadero() != null && e.getParqueadero().getId() == parqueaderoId)
                .filter(e -> !cajaDAO.operarioTieneCajaAsignada(e.getId()))
                .collect(Collectors.toList());

        operarios = FXCollections.observableArrayList(operariosList);
        cmbOperarios.setItems(operarios);
        cmbOperarios.setDisable(operarios.isEmpty());
        // Si hay operarios disponibles y la caja no es reservada, se puede asignar
        btnAsignarCaja.setDisable(operarios.isEmpty() || esCajaReservada(cajaSeleccionada));
    }

    private void cargarOperariosAsignados(int cajaId) {
        Empleado asignado = cajaDAO.obtenerOperarioAsignadoACaja(cajaId);
        ObservableList<Empleado> listaAsignados = FXCollections.observableArrayList();
        if (asignado != null) {
            listaAsignados.add(asignado);
            operarioSeleccionado = asignado;
        } else {
            operarioSeleccionado = null;
        }
        tablaOperarios.setItems(listaAsignados);

        btnAsignarCaja.setDisable(asignado != null);
        btnDesasignarCaja.setDisable(asignado == null);
    }

    private void cargarDatosCaja(Caja caja) {
        txtNombre.setText(caja.getNombre());
        chkActiva.setSelected(caja.isActiva());
        if (caja.getParqueadero() != null) {
            lblParqueadero.setText("Parqueadero: " + caja.getParqueadero().getNombre());
        } else {
            lblParqueadero.setText("Parqueadero: N/A");
        }
        boolean reservada = esCajaReservada(caja);
        btnActualizar.setDisable(reservada);
        btnEliminar.setDisable(reservada || caja.getParqueadero() == null);
        btnAsignarCaja.setDisable(reservada);
        if (reservada) {
            mostrarInfo("Esta caja está reservada para el administrador y no puede modificarse ni asignarse.");
        }
    }

    @FXML
    private void actualizarCaja() {
        if (cajaSeleccionada == null) {
            mostrarError("Seleccione una caja");
            return;
        }

        if (cajaDAO.esCajaAdministrativa(cajaSeleccionada.getId())) {
            mostrarError("La caja del administrador no puede editarse.");
            return;
        }

        if (validarCampos()) {
            return;
        }

        String nuevoNombre = txtNombre.getText().trim();
        boolean activa = chkActiva.isSelected();

        if (esCajaReservada(cajaSeleccionada)) {
            mostrarError("La caja del administrador no puede editarse.");
            return;
        }

        cajaSeleccionada.setNombre(nuevoNombre);
        cajaSeleccionada.setActiva(activa);

        if (cajaDAO.actualizar(cajaSeleccionada)) {
            mostrarInfo("Caja actualizada exitosamente");
            cargarCajas();
        } else {
            mostrarError("Error al actualizar la caja");
        }
    }

    @FXML
    private void eliminarCaja() {
        if (cajaSeleccionada == null) {
            mostrarError("Seleccione una caja");
            return;
        }

        if (cajaDAO.esCajaAdministrativa(cajaSeleccionada.getId())) {
            mostrarError("La caja del administrador no se puede eliminar.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Está seguro de eliminar esta caja?");
        confirmacion.setContentText("Esta acción eliminará también todas las asignaciones a operarios");

        confirmacion.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (cajaDAO.eliminar(cajaSeleccionada.getId())) {
                    mostrarInfo("Caja eliminada exitosamente");
                    limpiarFormulario();
                    cargarCajas();
                } else {
                    mostrarError("Error al eliminar la caja. Verifique que no tenga turnos activos.");
                }
            }
        });
    }

    @FXML
    private void nuevaCaja() {
        limpiarFormulario();
    }

    @FXML
    private void asignarCaja() {
        if (cajaSeleccionada == null) {
            mostrarError("Seleccione una caja");
            return;
        }

        if (cajaDAO.esCajaAdministrativa(cajaSeleccionada.getId())) {
            mostrarError("La caja seleccionada está reservada para el administrador.");
            return;
        }

        if (cmbOperarios.getValue() == null) {
            mostrarError("Seleccione un operario");
            return;
        }

        Empleado operario = cmbOperarios.getValue();

        if (cajaDAO.cajaTieneOperarioAsignado(cajaSeleccionada.getId())) {
            mostrarError("La caja ya está asignada. Desasigne primero antes de reasignar.");
            return;
        }

        if (cajaDAO.asignarCajaAOperario(operario.getId(), cajaSeleccionada.getId())) {
            mostrarInfo("Caja asignada exitosamente al operario");
            cargarOperariosAsignados(cajaSeleccionada.getId());
            cmbOperarios.setValue(null);
            cargarOperarios(); // se recarga lista de disponibles
        } else {
            mostrarError("Error al asignar la caja. Puede que ya esté asignada.");
        }
    }

    @FXML
    private void desasignarCaja() {
        if (cajaSeleccionada == null || operarioSeleccionado == null) {
            mostrarError("Seleccione una caja y un operario");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar desasignación");
        confirmacion.setHeaderText("¿Está seguro de desasignar esta caja del operario?");

        confirmacion.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (cajaDAO.desasignarCajaDeOperario(operarioSeleccionado.getId(), cajaSeleccionada.getId())) {
                    mostrarInfo("Caja desasignada exitosamente");
                    cargarOperariosAsignados(cajaSeleccionada.getId());
                    cargarOperarios();
                } else {
                    mostrarError("Error al desasignar la caja");
                }
            }
        });
    }

    private void limpiarFormulario() {
        txtNombre.clear();
        chkActiva.setSelected(true);
        lblParqueadero.setText("Parqueadero: -");
        cajaSeleccionada = null;
        tablaCajas.getSelectionModel().clearSelection();
        btnActualizar.setDisable(true);
        btnEliminar.setDisable(true);
        tablaOperarios.getItems().clear();
        operarios = FXCollections.observableArrayList();
        cmbOperarios.setItems(operarios);
        cmbOperarios.setValue(null);
        cmbOperarios.setDisable(true);
        btnAsignarCaja.setDisable(true);
        btnDesasignarCaja.setDisable(true);
    }

    private boolean esCajaReservada(Caja caja) {
        return caja != null && CajaDAO.NOMBRE_CAJA_ADMIN.equalsIgnoreCase(caja.getNombre());
    }

    private boolean validarCampos() {
        // Solo validar si es caja reservada cuando se está editando (no creando)
        if (cajaSeleccionada != null && esCajaReservada(cajaSeleccionada)) {
            mostrarError("La caja del administrador no puede editarse.");
            return true;
        }
        if (txtNombre.getText().trim().isEmpty()) {
            mostrarError("El nombre de la caja es obligatorio");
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
