package com.parqueadero.controller;

import com.parqueadero.dao.MensualidadDAO;
import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.dao.CupoDAO;
import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.model.Cupo;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.format.DateTimeFormatter;

public class UsuarioMensualidadController {

    @FXML private TableView<MensualidadTabla> tblMensualidades;

    @FXML private TableColumn<MensualidadTabla, Integer> colId;
    @FXML private TableColumn<MensualidadTabla, String> colUsuario;
    @FXML private TableColumn<MensualidadTabla, String> colCupo;
    @FXML private TableColumn<MensualidadTabla, String> colFechaInicio;
    @FXML private TableColumn<MensualidadTabla, String> colFechaFin;
    @FXML private TableColumn<MensualidadTabla, String> colActivo;
    @FXML private TableColumn<MensualidadTabla, String> colValorPago;
    @FXML private TableColumn<MensualidadTabla, String> colFechaPago;

    private final MensualidadDAO mensualidadDAO = new MensualidadDAO();
    private final UsuarioVehiculoDAO usuarioDAO = new UsuarioVehiculoDAO();
    private final CupoDAO cupoDAO = new CupoDAO();

    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final DateTimeFormatter formatoFechaHora = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    public void initialize() {
        configurarColumnas();
        cargarMensualidades();
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
        colCupo.setCellValueFactory(new PropertyValueFactory<>("cupo"));
        colFechaInicio.setCellValueFactory(new PropertyValueFactory<>("fechaInicio"));
        colFechaFin.setCellValueFactory(new PropertyValueFactory<>("fechaFin"));
        colActivo.setCellValueFactory(new PropertyValueFactory<>("activo"));
        colValorPago.setCellValueFactory(new PropertyValueFactory<>("valorPago"));
        colFechaPago.setCellValueFactory(new PropertyValueFactory<>("fechaPago"));
    }

    @FXML
    public void recargar() {
        cargarMensualidades();
    }

    private void cargarMensualidades() {
        ObservableList<MensualidadTabla> listaTabla = FXCollections.observableArrayList();

        for (Mensualidad m : mensualidadDAO.listarTodos()) {

            UsuarioVehiculo usuario = usuarioDAO.obtenerPorId(m.getUsuarioId());
            Cupo cupo = cupoDAO.obtenerPorId(m.getCupoId());

            String usuarioTxt = "Desconocido";
            if (usuario != null) {
                usuarioTxt = usuario.getNombre() + " (" + usuario.getPlaca() + ")";
            }

            String cupoTxt = (cupo != null) ? cupo.getCodigo() : "N/A";

            String fechaIni = (m.getFechaInicio() != null)
                    ? m.getFechaInicio().format(formatoFecha)
                    : "—";

            String fechaFin = (m.getFechaFin() != null)
                    ? m.getFechaFin().format(formatoFecha)
                    : "—";

            String valorPago = (m.getValorPagado() > 0)
                    ? "$ " + m.getValorPagado()
                    : "—";

            String fechaPago = (m.getFechaPago() != null)
                    ? m.getFechaPago().format(formatoFechaHora)
                    : "—";

            listaTabla.add(new MensualidadTabla(
                    m.getId(),
                    usuarioTxt,
                    cupoTxt,
                    fechaIni,
                    fechaFin,
                    m.isActivo() ? "Activa" : "Inactiva",
                    valorPago,
                    fechaPago
            ));
        }

        tblMensualidades.setItems(listaTabla);
    }


    // --------------------------------------------------------------------
    // Clase para mostrar en la tabla (ESTA PARTE YA ESTABA BIEN)
    // --------------------------------------------------------------------
    public static class MensualidadTabla {

        private final int id;
        private final String usuario;
        private final String cupo;
        private final String fechaInicio;
        private final String fechaFin;
        private final String activo;
        private final String valorPago;
        private final String fechaPago;

        public MensualidadTabla(int id, String usuario, String cupo,
                                String fechaInicio, String fechaFin,
                                String activo, String valorPago, String fechaPago) {
            this.id = id;
            this.usuario = usuario;
            this.cupo = cupo;
            this.fechaInicio = fechaInicio;
            this.fechaFin = fechaFin;
            this.activo = activo;
            this.valorPago = valorPago;
            this.fechaPago = fechaPago;
        }

        public int getId() { return id; }
        public String getUsuario() { return usuario; }
        public String getCupo() { return cupo; }
        public String getFechaInicio() { return fechaInicio; }
        public String getFechaFin() { return fechaFin; }
        public String getActivo() { return activo; }
        public String getValorPago() { return valorPago; }
        public String getFechaPago() { return fechaPago; }
    }
}