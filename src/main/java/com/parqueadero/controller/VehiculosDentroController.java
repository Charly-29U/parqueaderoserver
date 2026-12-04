package com.parqueadero.controller;

import com.parqueadero.model.Cupo;
import com.parqueadero.model.Ticket;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.TicketService;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class VehiculosDentroController implements Initializable {

    @FXML private TableView<Ticket> tblTickets;
    @FXML private TableColumn<Ticket, String> colCodigo;
    @FXML private TableColumn<Ticket, String> colPlaca;
    @FXML private TableColumn<Ticket, String> colCupo;
    @FXML private TableColumn<Ticket, String> colFechaEntrada;
    @FXML private TableColumn<Ticket, String> colTiempo;

    private TicketService ticketService;
    private CupoService cupoService;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ticketService = TicketService.getInstancia();
        cupoService = CupoService.getInstancia();

        configurarColumnas();
        cargarTickets();
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getCodigoTicket()));

        colPlaca.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPlaca()));

        colFechaEntrada.setCellValueFactory(data -> {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            return new SimpleStringProperty(
                    data.getValue().getFechaEntrada().format(f)
            );
        });

        colTiempo.setCellValueFactory(data -> {
            long m = data.getValue().getMinutosEstacionado();
            return new SimpleStringProperty((m / 60) + "h " + (m % 60) + "m");
        });

        colCupo.setCellValueFactory(data -> {
            Integer id = data.getValue().getCupoId();
            Cupo c = (id != null) ? cupoService.obtenerPorId(id) : null;
            return new SimpleStringProperty(c != null ? c.getCodigo() : "Sin asignar");
        });
    }

    @FXML
    private void recargar() {
        cargarTickets();
    }

    private void cargarTickets() {
        tblTickets.getItems().setAll(ticketService.obtenerTicketsAbiertos());
    }
}
