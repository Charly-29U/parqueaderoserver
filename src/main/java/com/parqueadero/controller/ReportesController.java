package com.parqueadero.controller;

import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.Ticket;
import com.parqueadero.service.MensualidadService;
import com.parqueadero.service.ReporteService;
import com.parqueadero.service.TicketService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TableCell;
import javafx.scene.chart.*;
import javafx.geometry.Side;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.control.Tooltip;

/**
 * Controller de Reportes
 * Muestra tablas de tickets y mensualidades con sus ingresos
 */
public class ReportesController implements Initializable {

    // Filtros
    @FXML private DatePicker dpFechaInicio;
    @FXML private DatePicker dpFechaFin;
    @FXML private Button btnGenerarReporte;

    // KPIs
    @FXML private Label lblIngresosTotales;
    @FXML private Label lblIngresosTickets;
    @FXML private Label lblIngresosMensualidades;
    @FXML private Label lblCantidadTickets;
    @FXML private Label lblCantidadMensualidades;
    @FXML private Label lblCuposTotal;
    @FXML private Label lblCuposDisponibles;
    @FXML private Label lblCuposOcupados;
    @FXML private Label lblCuposMantenimiento;

    // Tablas
    @FXML private TabPane tabPaneTablas;
    @FXML private TableView<Ticket> tablaTickets;
    @FXML private TableColumn<Ticket, String> colPlaca;
    @FXML private TableColumn<Ticket, String> colFechaEntrada;
    @FXML private TableColumn<Ticket, String> colFechaSalida;
    @FXML private TableColumn<Ticket, Double> colValor;
    @FXML
    private TableColumn<Ticket, String> colEstado;
    @FXML
    private TableColumn<Ticket, String> colMotivoAnulacion;

    @FXML private TableView<Mensualidad> tablaMensualidades;
    @FXML private TableColumn<Mensualidad, String> colMensualidadUsuario;
    @FXML private TableColumn<Mensualidad, String> colMensualidadFechaInicio;
    @FXML private TableColumn<Mensualidad, String> colMensualidadFechaFin;
    @FXML private TableColumn<Mensualidad, Double> colMensualidadValor;
    @FXML private Label lblTotalIngresosTickets;
    @FXML private Label lblTotalIngresosMensualidades;

    // Nuevas tablas de estadísticas
    @FXML private TableView<Map<String, Object>> tablaCuposPorParqueadero;
    @FXML private TableColumn<Map<String, Object>, String> colCuposParqueadero;
    @FXML private TableColumn<Map<String, Object>, Integer> colCuposTotal;
    @FXML private TableColumn<Map<String, Object>, Integer> colCuposDisponibles;
    @FXML private TableColumn<Map<String, Object>, Integer> colCuposOcupados;
    @FXML private TableColumn<Map<String, Object>, Integer> colCuposReservados;
    @FXML private TableColumn<Map<String, Object>, Integer> colCuposMant;
    @FXML private TableColumn<Map<String, Object>, Double> colCuposOcupacion;

    @FXML private TableView<Map<String, Object>> tablaEmpleados;
    @FXML private TableColumn<Map<String, Object>, String> colEmpleadoNombre;
    @FXML private TableColumn<Map<String, Object>, String> colEmpleadoRol;
    @FXML private TableColumn<Map<String, Object>, String> colEmpleadoParqueadero;
    @FXML private TableColumn<Map<String, Object>, Integer> colEmpleadoTickets;
    @FXML private TableColumn<Map<String, Object>, Double> colEmpleadoIngresos;

    @FXML private TableView<Map<String, Object>> tablaParqueaderos;
    @FXML private TableColumn<Map<String, Object>, String> colParqueaderoNombre;
    @FXML private TableColumn<Map<String, Object>, String> colParqueaderoCiudad;
    @FXML private TableColumn<Map<String, Object>, Integer> colParqueaderoTickets;
    @FXML private TableColumn<Map<String, Object>, Integer> colParqueaderoMensualidades;
    @FXML private TableColumn<Map<String, Object>, Double> colParqueaderoIngresos;

    @FXML private TableView<Map<String, Object>> tablaTopPlacas;
    @FXML private TableColumn<Map<String, Object>, String> colTopPlaca;
    @FXML private TableColumn<Map<String, Object>, String> colTopNombre;
    @FXML private TableColumn<Map<String, Object>, String> colTopTipo;
    @FXML private TableColumn<Map<String, Object>, Integer> colTopVisitas;
    @FXML private TableColumn<Map<String, Object>, Double> colTopGastado;

    @FXML private TableView<Map<String, Object>> tablaTipoVehiculo;
    @FXML private TableColumn<Map<String, Object>, String> colTipoVehiculo;
    @FXML private TableColumn<Map<String, Object>, Integer> colTipoCantidad;
    @FXML private TableColumn<Map<String, Object>, Double> colTipoIngresos;
    @FXML private TableColumn<Map<String, Object>, Double> colTipoPromedio;
    @FXML private TableColumn<Map<String, Object>, Long> colTipoTiempo;

    // Gráficas - Tipos únicos y apropiados
    @FXML private BarChart<String, Number> graficaDistribucionIngresos; // Horizontal para comparar Tickets vs Mensualidades
    @FXML private BarChart<String, Number> graficaIngresosParqueaderos; // Barras agrupadas simples
    @FXML private LineChart<String, Number> graficaEvolucionIngresos; // Tendencia temporal
    @FXML private BarChart<String, Number> graficaEntradasSalidas; // Entradas vs Salidas agrupadas
    @FXML private BarChart<String, Number> graficaOcupacionPorHora; // Ocupación por hora del día
    @FXML private BarChart<String, Number> graficaPermanenciaVehiculos; // Min/Promedio/Max por tipo
    @FXML private LineChart<String, Number> graficaIngresosPorHora; // Ingresos por hora del día

    private ReporteService reporteService;
    private TicketService ticketService;
    private MensualidadService mensualidadService;

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        reporteService = ReporteService.getInstancia();
        ticketService = TicketService.getInstancia();
        mensualidadService = MensualidadService.getInstancia();

        // Valores por defecto: últimos 30 días
        dpFechaInicio.setValue(LocalDate.now().minusDays(30));
        dpFechaFin.setValue(LocalDate.now());

        configurarTablas();

        // Configurar tooltips y estilos
        configurarTooltips();

        // Cargar reporte inicial
        generarReporte();

        // Cargar estadísticas de cupos (no dependen de fechas)
        actualizarEstadisticasCupos();
    }

    private void configurarTooltips() {
        // Agregar tooltips informativos a los KPIs
        if (lblIngresosTotales != null) {
            Tooltip tooltip = new Tooltip("Suma total de ingresos por tickets y mensualidades en el período seleccionado");
            Tooltip.install(lblIngresosTotales.getParent(), tooltip);
        }
        if (lblCantidadTickets != null) {
            Tooltip tooltip = new Tooltip("Cantidad total de tickets cerrados en el período");
            Tooltip.install(lblCantidadTickets.getParent(), tooltip);
        }
    }

    private void configurarTablas() {
        // Tabla Tickets
        colPlaca.setCellValueFactory(new PropertyValueFactory<>("placa"));
        colFechaEntrada.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getFechaEntrada() != null
                                ? cellData.getValue().getFechaEntrada().format(FORMATO_FECHA_HORA)
                                : ""
                ));
        colFechaSalida.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getFechaSalida() != null
                                ? cellData.getValue().getFechaSalida().format(FORMATO_FECHA_HORA)
                                : "Abierto"
                ));
        colValor.setCellValueFactory(new PropertyValueFactory<>("valorPagado"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colMotivoAnulacion.setCellValueFactory(new PropertyValueFactory<>("motivoAnulacion"));


        // Tabla Mensualidades
        colMensualidadUsuario.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty("Usuario " + cellData.getValue().getUsuarioId()));
        colMensualidadFechaInicio.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getFechaInicio() != null
                                ? cellData.getValue().getFechaInicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                : ""
                ));
        colMensualidadFechaFin.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getFechaFin() != null
                                ? cellData.getValue().getFechaFin().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                : ""
                ));
        colMensualidadValor.setCellValueFactory(new PropertyValueFactory<>("valorPagado"));

        // Configurar tablas de estadísticas
        configurarTablasEstadisticas();
    }

    private void configurarTablasEstadisticas() {
        // Tabla Cupos por Parqueadero
        if (tablaCuposPorParqueadero != null && colCuposParqueadero != null) {
            colCuposParqueadero.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("parqueadero", "")));
            colCuposTotal.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("total_cupos", 0)).asObject());
            colCuposDisponibles.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("disponibles", 0)).asObject());
            colCuposOcupados.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("ocupados", 0)).asObject());
            colCuposReservados.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("reservados", 0)).asObject());
            colCuposMant.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("mantenimiento", 0)).asObject());
            colCuposOcupacion.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("ocupacion_porcentaje", 0.0)).asObject());
            colCuposOcupacion.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("%.2f%%", item));
                    }
                }
            });
        }

        // Tabla Empleados
        if (tablaEmpleados != null && colEmpleadoNombre != null) {
            colEmpleadoNombre.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("empleado", "")));
            colEmpleadoRol.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("rol", "")));
            colEmpleadoParqueadero.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("parqueadero", "")));
            colEmpleadoTickets.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("tickets_procesados", 0)).asObject());
            colEmpleadoIngresos.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("ingresos_generados", 0.0)).asObject());
            colEmpleadoIngresos.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("$%,.2f", item));
                    }
                }
            });
        }

        // Tabla Parqueaderos
        if (tablaParqueaderos != null && colParqueaderoNombre != null) {
            colParqueaderoNombre.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("parqueadero", "")));
            colParqueaderoCiudad.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("ciudad", "")));
            colParqueaderoTickets.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("tickets", 0)).asObject());
            colParqueaderoMensualidades.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("mensualidades", 0)).asObject());
            colParqueaderoIngresos.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("ingresos_totales", 0.0)).asObject());
            colParqueaderoIngresos.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("$%,.2f", item));
                    }
                }
            });
        }

        // Tabla Top Placas
        if (tablaTopPlacas != null && colTopPlaca != null) {
            colTopPlaca.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("placa", "")));
            colTopNombre.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("nombre_usuario", "")));
            colTopTipo.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("tipo_vehiculo", "")));
            colTopVisitas.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("cantidad_visitas", 0)).asObject());
            colTopGastado.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("total_gastado", 0.0)).asObject());
            colTopGastado.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("$%,.2f", item));
                    }
                }
            });
        }

        // Tabla Tipo Vehículo
        if (tablaTipoVehiculo != null && colTipoVehiculo != null) {
            colTipoVehiculo.setCellValueFactory(data ->
                    new SimpleStringProperty((String) data.getValue().getOrDefault("tipo_vehiculo", "")));
            colTipoCantidad.setCellValueFactory(data ->
                    new SimpleIntegerProperty((Integer) data.getValue().getOrDefault("cantidad_tickets", 0)).asObject());
            colTipoIngresos.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("ingresos", 0.0)).asObject());
            colTipoPromedio.setCellValueFactory(data ->
                    new SimpleDoubleProperty((Double) data.getValue().getOrDefault("promedio_ticket", 0.0)).asObject());
            colTipoTiempo.setCellValueFactory(data ->
                    new SimpleLongProperty((Long) data.getValue().getOrDefault("tiempo_promedio_minutos", 0L)).asObject());
            colTipoIngresos.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("$%,.2f", item));
                    }
                }
            });
            colTipoPromedio.setCellFactory(column -> new TableCell<Map<String, Object>, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(String.format("$%,.2f", item));
                    }
                }
            });
        }
    }

    @FXML
    private void generarReporte() {
        if (dpFechaInicio.getValue() == null || dpFechaFin.getValue() == null) {
            mostrarError("Seleccione las fechas");
            return;
        }

        LocalDateTime fechaInicio = dpFechaInicio.getValue().atStartOfDay();
        LocalDateTime fechaFin = dpFechaFin.getValue().atTime(23, 59, 59);

        if (fechaFin.isBefore(fechaInicio)) {
            mostrarError("La fecha fin no puede ser anterior a la fecha inicio");
            return;
        }

        // Actualizar KPIs
        actualizarKPIs(fechaInicio, fechaFin);

        // Actualizar tablas
        actualizarTablas(fechaInicio, fechaFin);

        // Actualizar nuevas tablas de estadísticas
        actualizarTablasEstadisticas(fechaInicio, fechaFin);

        // Actualizar gráficas
        actualizarGraficas(fechaInicio, fechaFin);
    }

    private void actualizarKPIs(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        double ingresosTotales = reporteService.obtenerIngresosTotales(fechaInicio, fechaFin);
        double ingresosTickets = reporteService.obtenerIngresosTickets(fechaInicio, fechaFin);
        double ingresosMensualidades = reporteService.obtenerIngresosMensualidades(fechaInicio, fechaFin);
        int cantidadTickets = reporteService.obtenerCantidadTickets(fechaInicio, fechaFin);
        int cantidadMensualidades = reporteService.obtenerCantidadMensualidades(fechaInicio, fechaFin);

        // Calcular promedios y métricas adicionales
        double ticketPromedio = cantidadTickets > 0 ? ingresosTickets / cantidadTickets : 0;
        long tiempoPromedio = reporteService.obtenerTiempoPromedioMinutos(fechaInicio, fechaFin);
        double ocupacionPromedio = reporteService.obtenerOcupacionPromedio(fechaInicio, fechaFin);

        lblIngresosTotales.setText(String.format("$%,.0f", ingresosTotales));
        lblIngresosTickets.setText(String.format("$%,.0f", ingresosTickets));
        lblIngresosMensualidades.setText(String.format("$%,.0f", ingresosMensualidades));
        lblCantidadTickets.setText(String.format("%,d", cantidadTickets));
        lblCantidadMensualidades.setText(String.format("%,d", cantidadMensualidades));

        // Actualizar tooltips con información adicional
        if (lblIngresosTotales != null) {
            String tooltipText = String.format(
                    "Ingresos Totales: $%,.2f\n" +
                            "Ticket Promedio: $%,.2f\n" +
                            "Tiempo Promedio: %d minutos\n" +
                            "Ocupación Promedio: %.1f%%",
                    ingresosTotales, ticketPromedio, tiempoPromedio, ocupacionPromedio
            );
            Tooltip tooltip = new Tooltip(tooltipText);
            Tooltip.install(lblIngresosTotales.getParent(), tooltip);
        }
    }

    private void actualizarTablas(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        // Tabla de Tickets
        if (tablaTickets != null) {
            List<Ticket> tickets = ticketService.obtenerTicketsPorFecha(fechaInicio, fechaFin);
            tablaTickets.getItems().setAll(tickets);

            // Calcular total de ingresos de tickets
            double totalIngresosTickets = tickets.stream()
                    .filter(t -> t.getValorPagado() != null)
                    .mapToDouble(Ticket::getValorPagado)
                    .sum();

            if (lblTotalIngresosTickets != null) {
                lblTotalIngresosTickets.setText(String.format("Total Ingresos: $%,.2f", totalIngresosTickets));
            }
        }

        // Tabla de Mensualidades
        if (tablaMensualidades != null) {
            List<Mensualidad> mensualidades = mensualidadService.listarTodos();
            List<Mensualidad> mensualidadesFiltradas = mensualidades.stream()
                    .filter(m -> m.getFechaPago() != null
                            && !m.getFechaPago().isBefore(fechaInicio)
                            && !m.getFechaPago().isAfter(fechaFin))
                    .toList();
            tablaMensualidades.getItems().setAll(mensualidadesFiltradas);

            // Calcular total de ingresos de mensualidades
            double totalIngresosMensualidades = mensualidadesFiltradas.stream()
                    .mapToDouble(Mensualidad::getValorPagado)
                    .sum();

            if (lblTotalIngresosMensualidades != null) {
                lblTotalIngresosMensualidades.setText(String.format("Total Ingresos: $%,.2f", totalIngresosMensualidades));
            }
        }
    }

    private void actualizarEstadisticasCupos() {
        Map<String, Integer> estadisticas = reporteService.obtenerEstadisticasCupos();
        if (lblCuposTotal != null) lblCuposTotal.setText(String.format("%,d", estadisticas.getOrDefault("total", 0)));
        if (lblCuposDisponibles != null) lblCuposDisponibles.setText(String.format("%,d", estadisticas.getOrDefault("disponibles", 0)));
        if (lblCuposOcupados != null) lblCuposOcupados.setText(String.format("%,d", estadisticas.getOrDefault("ocupados", 0)));
        if (lblCuposMantenimiento != null) lblCuposMantenimiento.setText(String.format("%,d", estadisticas.getOrDefault("mantenimiento", 0)));

        // Actualizar tabla de cupos por parqueadero
        if (tablaCuposPorParqueadero != null) {
            List<Map<String, Object>> datos = reporteService.obtenerEstadisticasCuposPorParqueadero();
            tablaCuposPorParqueadero.getItems().setAll(datos);
        }
    }

    private void actualizarTablasEstadisticas(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        // Tabla de Empleados
        if (tablaEmpleados != null) {
            List<Map<String, Object>> datos = reporteService.obtenerEstadisticasEmpleados(fechaInicio, fechaFin);
            tablaEmpleados.getItems().setAll(datos);
        }

        // Tabla de Parqueaderos
        if (tablaParqueaderos != null) {
            List<Map<String, Object>> datos = reporteService.obtenerEstadisticasParqueaderos(fechaInicio, fechaFin);
            tablaParqueaderos.getItems().setAll(datos);
        }

        // Tabla Top Placas
        if (tablaTopPlacas != null) {
            List<Map<String, Object>> datos = reporteService.obtenerTopPlacasFrecuentes(fechaInicio, fechaFin, 10);
            tablaTopPlacas.getItems().setAll(datos);
        }

        // Tabla Tipo Vehículo
        if (tablaTipoVehiculo != null) {
            List<Map<String, Object>> datos = reporteService.obtenerDistribucionPorTipoVehiculo(fechaInicio, fechaFin);
            tablaTipoVehiculo.getItems().setAll(datos);
        }
    }

    private void actualizarGraficas(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        // 1. Gráfica de distribución Tickets vs Mensualidades (BarChart simple y claro)
        if (graficaDistribucionIngresos != null) {
            Map<String, Double> distribucion = reporteService.obtenerDistribucionIngresos(fechaInicio, fechaFin);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Ingresos");

            for (Map.Entry<String, Double> entry : distribucion.entrySet()) {
                if (entry.getValue() > 0) {
                    series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
                }
            }

            graficaDistribucionIngresos.getData().clear();
            graficaDistribucionIngresos.getData().add(series);
            graficaDistribucionIngresos.setTitle("Tickets vs Mensualidades");
            graficaDistribucionIngresos.setLegendVisible(false);
            graficaDistribucionIngresos.setAnimated(true);
        }

        // 2. Gráfica de ingresos por parqueadero (BarChart simple - fácil de comparar)
        if (graficaIngresosParqueaderos != null) {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Ingresos Totales");
            List<Map<String, Object>> parqueaderos = reporteService.obtenerEstadisticasParqueaderos(fechaInicio, fechaFin);
            for (Map<String, Object> p : parqueaderos) {
                String nombre = (String) p.get("parqueadero");
                Double ingresos = (Double) p.get("ingresos_totales");
                if (ingresos > 0) {
                    series.getData().add(new XYChart.Data<>(nombre, ingresos));
                }
            }
            graficaIngresosParqueaderos.getData().clear();
            graficaIngresosParqueaderos.getData().add(series);
            graficaIngresosParqueaderos.setTitle("Ingresos por Parqueadero");
            graficaIngresosParqueaderos.setLegendVisible(false);
            graficaIngresosParqueaderos.setAnimated(true);
        }

        // 3. Gráfica de evolución diaria (LineChart - solo total para claridad)
        if (graficaEvolucionIngresos != null) {
            Map<String, Map<String, Double>> ingresosDiarios = reporteService.obtenerIngresosDiarios(fechaInicio, fechaFin);
            XYChart.Series<String, Number> seriesTotal = new XYChart.Series<>();
            seriesTotal.setName("Ingresos Totales");

            for (Map.Entry<String, Map<String, Double>> entry : ingresosDiarios.entrySet()) {
                String fecha = entry.getKey();
                Map<String, Double> valores = entry.getValue();
                double tickets = valores.getOrDefault("Tickets", 0.0);
                double mensualidades = valores.getOrDefault("Mensualidades", 0.0);
                double total = tickets + mensualidades;

                seriesTotal.getData().add(new XYChart.Data<>(fecha, total));
            }

            graficaEvolucionIngresos.getData().clear();
            graficaEvolucionIngresos.getData().add(seriesTotal);
            graficaEvolucionIngresos.setTitle("Tendencia de Ingresos Diarios");
            graficaEvolucionIngresos.setLegendVisible(true);
            graficaEvolucionIngresos.setAnimated(true);
            graficaEvolucionIngresos.setCreateSymbols(true);
        }

        // 4. Gráfica de Entradas vs Salidas (BarChart agrupado - muy útil)
        if (graficaEntradasSalidas != null) {
            Map<String, Map<String, Integer>> entradasSalidas = reporteService.obtenerEntradasSalidas(fechaInicio, fechaFin);
            XYChart.Series<String, Number> seriesEntradas = new XYChart.Series<>();
            seriesEntradas.setName("Entradas");
            XYChart.Series<String, Number> seriesSalidas = new XYChart.Series<>();
            seriesSalidas.setName("Salidas");

            for (Map.Entry<String, Map<String, Integer>> entry : entradasSalidas.entrySet()) {
                String fecha = entry.getKey();
                Map<String, Integer> valores = entry.getValue();
                int entradas = valores.getOrDefault("Entradas", 0);
                int salidas = valores.getOrDefault("Salidas", 0);

                seriesEntradas.getData().add(new XYChart.Data<>(fecha, entradas));
                seriesSalidas.getData().add(new XYChart.Data<>(fecha, salidas));
            }

            graficaEntradasSalidas.getData().clear();
            graficaEntradasSalidas.getData().addAll(seriesEntradas, seriesSalidas);
            graficaEntradasSalidas.setTitle("Entradas vs Salidas por Día");
            graficaEntradasSalidas.setLegendVisible(true);
            graficaEntradasSalidas.setAnimated(true);
        }

        // 5. Gráfica de ocupación por hora (BarChart - simple y claro)
        if (graficaOcupacionPorHora != null) {
            Map<Integer, Double> ocupacionPorHora = reporteService.obtenerOcupacionPorHora(fechaInicio, fechaFin);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Ocupación (%)");

            for (int hora = 0; hora < 24; hora++) {
                double ocupacion = ocupacionPorHora.getOrDefault(hora, 0.0);
                series.getData().add(new XYChart.Data<>(String.format("%02d:00", hora), ocupacion));
            }

            graficaOcupacionPorHora.getData().clear();
            graficaOcupacionPorHora.getData().add(series);
            graficaOcupacionPorHora.setTitle("Ocupación Promedio por Hora del Día");
            graficaOcupacionPorHora.setLegendVisible(false);
            graficaOcupacionPorHora.setAnimated(true);
        }

        // 6. Gráfica de permanencia por tipo de vehículo (BarChart con múltiples series - Min/Promedio/Max)
        if (graficaPermanenciaVehiculos != null) {
            Map<String, Map<String, Long>> permanencia = reporteService.obtenerPermanenciaTipoVehiculo(fechaInicio, fechaFin);
            XYChart.Series<String, Number> seriesMin = new XYChart.Series<>();
            seriesMin.setName("Mínimo (min)");
            XYChart.Series<String, Number> seriesProm = new XYChart.Series<>();
            seriesProm.setName("Promedio (min)");
            XYChart.Series<String, Number> seriesMax = new XYChart.Series<>();
            seriesMax.setName("Máximo (min)");

            for (Map.Entry<String, Map<String, Long>> entry : permanencia.entrySet()) {
                String tipo = entry.getKey();
                Map<String, Long> valores = entry.getValue();
                seriesMin.getData().add(new XYChart.Data<>(tipo, valores.getOrDefault("minimo", 0L)));
                seriesProm.getData().add(new XYChart.Data<>(tipo, valores.getOrDefault("promedio", 0L)));
                seriesMax.getData().add(new XYChart.Data<>(tipo, valores.getOrDefault("maximo", 0L)));
            }

            graficaPermanenciaVehiculos.getData().clear();
            graficaPermanenciaVehiculos.getData().addAll(seriesMin, seriesProm, seriesMax);
            graficaPermanenciaVehiculos.setTitle("Tiempo de Permanencia por Tipo de Vehículo");
            graficaPermanenciaVehiculos.setLegendVisible(true);
            graficaPermanenciaVehiculos.setAnimated(true);
        }

        // 7. Gráfica de ingresos por hora del día (LineChart - muestra picos de facturación)
        if (graficaIngresosPorHora != null) {
            // Obtener ticket promedio por hora del período
            Map<Integer, Double> ticketPromedioPorHora = reporteService.obtenerTicketPromedioPorHora(fechaInicio, fechaFin);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Ticket Promedio ($)");

            for (int hora = 0; hora < 24; hora++) {
                double promedio = ticketPromedioPorHora.getOrDefault(hora, 0.0);
                series.getData().add(new XYChart.Data<>(String.format("%02d:00", hora), promedio));
            }

            graficaIngresosPorHora.getData().clear();
            graficaIngresosPorHora.getData().add(series);
            graficaIngresosPorHora.setTitle("Ticket Promedio por Hora del Día");
            graficaIngresosPorHora.setLegendVisible(true);
            graficaIngresosPorHora.setAnimated(true);
            graficaIngresosPorHora.setCreateSymbols(true);
        }
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}