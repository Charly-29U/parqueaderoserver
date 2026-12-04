package com.parqueadero.controller;

import com.parqueadero.dao.EmpleadoDAO;
import com.parqueadero.dao.TurnoDAO;
import com.parqueadero.dao.CajaDAO;
import com.parqueadero.model.CierreCaja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Turno;
import com.parqueadero.model.Caja;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CierreCajaService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class CierresCajaAdminController {

    @FXML
    private TableView<CierreCaja> tblCierres;
    @FXML
    private TableColumn<CierreCaja, Integer> colId;
    @FXML
    private TableColumn<CierreCaja, String> colOperario;
    @FXML
    private TableColumn<CierreCaja, String> colCaja;
    @FXML
    private TableColumn<CierreCaja, String> colInicio;
    @FXML
    private TableColumn<CierreCaja, String> colCierre;
    @FXML
    private TableColumn<CierreCaja, String> colMontoInicial;
    @FXML
    private TableColumn<CierreCaja, String> colMontoFinal;
    @FXML
    private TableColumn<CierreCaja, String> colEsperado;
    @FXML
    private TableColumn<CierreCaja, String> colDiferencia;
    @FXML
    private TableColumn<CierreCaja, String> colEstado;
    @FXML
    private TableColumn<CierreCaja, String> colMontoCorregido;
    @FXML
    private TableColumn<CierreCaja, String> colObsCorreccion;
    @FXML
    private TableColumn<CierreCaja, String> colFechaCorreccion;


    @FXML
    private Label lblMensaje;

    private final CierreCajaService cierreService = CierreCajaService.getInstancia();
    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final TurnoDAO turnoDAO = new TurnoDAO();
    private final CajaDAO cajaDAO = new CajaDAO();

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {
        configurarColumnas();
        refrescar();
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(data -> new javafx.beans.property.SimpleIntegerProperty(data.getValue().getId()).asObject());
        colEstado.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getEstadoAprobacion()));
        colDiferencia.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.format("$ %.2f", data.getValue().getDiferencia())));
        colEsperado.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.format("$ %.2f", data.getValue().getMontoEsperado())));
        colMontoFinal.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.format("$ %.2f", data.getValue().getMontoContado())));

        colOperario.setCellValueFactory(data -> {
            CierreCaja c = data.getValue();
            Turno t = turnoDAO.obtenerPorId(c.getTurnoId());
            Empleado emp = empleadoDAO.obtenerPorId(t.getEmpleadoId());
            String nombre = emp != null ? emp.getNombre() : ("ID " + t.getEmpleadoId());
            return new javafx.beans.property.SimpleStringProperty(nombre);
        });
        colCaja.setCellValueFactory(data -> {
            CierreCaja c = data.getValue();
            Turno t = turnoDAO.obtenerPorId(c.getTurnoId());
            Caja caja = cajaDAO.obtenerTodas().stream().filter(x -> x.getId() == t.getCajaId()).findFirst().orElse(null);
            String nombre = caja != null ? caja.getNombre() : ("ID " + t.getCajaId());
            return new javafx.beans.property.SimpleStringProperty(nombre);
        });
        colInicio.setCellValueFactory(data -> {
            CierreCaja c = data.getValue();
            Turno t = turnoDAO.obtenerPorId(c.getTurnoId());
            return new javafx.beans.property.SimpleStringProperty(t.getFechaInicio() != null ? t.getFechaInicio().format(FORMATO) : "-");
        });
        colCierre.setCellValueFactory(data -> {
            CierreCaja c = data.getValue();
            Turno t = turnoDAO.obtenerPorId(c.getTurnoId());
            return new javafx.beans.property.SimpleStringProperty(t.getFechaCierre() != null ? t.getFechaCierre().format(FORMATO) : "-");
        });
        colMontoInicial.setCellValueFactory(data -> {
            CierreCaja c = data.getValue();
            Turno t = turnoDAO.obtenerPorId(c.getTurnoId());
            return new javafx.beans.property.SimpleStringProperty(String.format("$ %.2f", t.getMontoInicial()));
        });
        // Monto corregido
        colMontoCorregido.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getMontoCorregido() != null ?
                                String.format("$ %.2f", data.getValue().getMontoCorregido()) :
                                "-"
                )
        );

        // Observación corrección
        colObsCorreccion.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getObservacionCorreccion() != null ?
                                data.getValue().getObservacionCorreccion() : "-"
                )
        );

        // Fecha corrección
        colFechaCorreccion.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getFechaCorreccion() != null ?
                                data.getValue().getFechaCorreccion().format(FORMATO) :
                                "-"
                )
        );


    }

    @FXML
    public void refrescar() {
        lblMensaje.setText("");
        List<CierreCaja> cierres = cierreService.listarPendientes();
        tblCierres.setItems(FXCollections.observableArrayList(cierres));
    }

    @FXML
    public void verDetalle() {
        CierreCaja seleccionado = tblCierres.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            lblMensaje.setText("Seleccione un cierre.");
            return;
        }
        Turno t = turnoDAO.obtenerPorId(seleccionado.getTurnoId());
        Empleado emp = empleadoDAO.obtenerPorId(t.getEmpleadoId());

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Detalle de cierre");
        alert.setHeaderText(null);
        StringBuilder sb = new StringBuilder();
        sb.append("Operario: ").append(emp != null ? emp.getNombre() : ("ID " + t.getEmpleadoId())).append("\n");
        sb.append("Caja: ").append(t.getCajaId()).append("\n");
        sb.append("Inicio: ").append(t.getFechaInicio() != null ? t.getFechaInicio().format(FORMATO) : "-").append("\n");
        sb.append("Cierre: ").append(t.getFechaCierre() != null ? t.getFechaCierre().format(FORMATO) : "-").append("\n\n");
        sb.append("Monto inicial: ").append(String.format("$ %.2f", t.getMontoInicial())).append("\n");
        sb.append("Monto esperado: ").append(String.format("$ %.2f", seleccionado.getMontoEsperado())).append("\n");
        sb.append("Monto contado: ").append(String.format("$ %.2f", seleccionado.getMontoContado())).append("\n");
        sb.append("Diferencia: ").append(String.format("$ %.2f", seleccionado.getDiferencia())).append("\n\n");
        sb.append("Observaciones operario: ").append(seleccionado.getObservacionesOperario() != null ? seleccionado.getObservacionesOperario() : "(sin observaciones)").append("\n");

        sb.append("Observación corrección: ").append(seleccionado.getObservacionCorreccion() != null ? seleccionado.getObservacionCorreccion() : "No hay correcciones").append("\n");
        sb.append("Monto corregido: ").append(seleccionado.getMontoCorregido() != null ? String.format("$ %.2f", seleccionado.getMontoCorregido()) : "No hay correcciones").append("\n");
        sb.append("Fecha corrección: ").append(seleccionado.getFechaCorreccion() != null ? seleccionado.getFechaCorreccion().format(FORMATO) : "No hay correcciones").append("\n");

        alert.setContentText(sb.toString());
        alert.showAndWait();
    }

    @FXML
    public void aprobar() {
        procesar("Aprobar");
    }

    @FXML
    public void rechazar() {
        procesar("Rechazar");
    }

    private void procesar(String accion) {
        lblMensaje.setText("");
        CierreCaja seleccionado = tblCierres.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            lblMensaje.setText("Seleccione un cierre.");
            return;
        }
        Empleado admin = autenticacionService.getEmpleadoActual();
        if (admin == null || admin.getRol() == null || !"admin".equalsIgnoreCase(admin.getRol().getNombre())) {
            lblMensaje.setText("Solo un administrador puede " + accion.toLowerCase() + " cierres.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(accion + " cierre");
        confirm.setHeaderText(null);
        confirm.setContentText("¿Seguro que desea " + accion.toLowerCase() + " el cierre " + seleccionado.getId() + "?");
        confirm.showAndWait().ifPresent(resp -> {
            if (resp == ButtonType.OK) {
                if ("Aprobar".equals(accion)) {
                    cierreService.aprobarCierre(seleccionado, admin.getId());
                } else {
                    cierreService.rechazarCierre(seleccionado, admin.getId());
                }
                refrescar();
            }
        });
    }
}
