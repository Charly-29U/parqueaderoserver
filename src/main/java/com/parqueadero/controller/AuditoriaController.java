package com.parqueadero.controller;

import com.parqueadero.dao.EmpleadoDAO;
import com.parqueadero.model.Auditoria;
import com.parqueadero.model.Empleado;
import com.parqueadero.service.AuditoriaService;
import com.parqueadero.service.AutenticacionService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

// Apache POI para Excel
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

// OpenPDF para PDF
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

public class AuditoriaController implements Initializable {

    @FXML private DatePicker dpFechaInicio;
    @FXML private DatePicker dpFechaFin;
    @FXML private ComboBox<String> cmbRol;
    @FXML private ComboBox<String> cmbTipoEvento;
    @FXML private ComboBox<String> cmbCategoria;
    @FXML private ComboBox<Empleado> cmbEmpleado;
    @FXML private TextField txtBusqueda;
    @FXML private Button btnBuscar;
    @FXML private Button btnLimpiar;
    @FXML private Button btnExportarPDF;
    @FXML private Button btnExportarExcel;
    @FXML private TableView<Auditoria> tablaAuditoria;
    @FXML private TableColumn<Auditoria, String> colFecha;
    @FXML private TableColumn<Auditoria, String> colEmpleado;
    @FXML private TableColumn<Auditoria, String> colRol;
    @FXML private TableColumn<Auditoria, String> colCategoria;
    @FXML private TableColumn<Auditoria, String> colAccion;
    @FXML private TableColumn<Auditoria, String> colDescripcion;
    @FXML private TableColumn<Auditoria, String> colEntidad;
    @FXML private TextArea txtDetalles;
    @FXML private Label lblTotalRegistros;
    @FXML private Label lblPagina;
    @FXML private Button btnAnterior;
    @FXML private Button btnSiguiente;

    private AuditoriaService auditoriaService;
    private EmpleadoDAO empleadoDAO;
    private AutenticacionService autenticacionService;

    private int paginaActual = 1;
    private static final int REGISTROS_POR_PAGINA = 50;
    private int totalRegistros = 0;

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        auditoriaService = AuditoriaService.getInstancia();
        empleadoDAO = new EmpleadoDAO();
        autenticacionService = AutenticacionService.getInstancia();

        configurarTabla();
        cargarCombos();
        configurarEventos();

        // Cargar datos iniciales (últimos 30 días)
        dpFechaInicio.setValue(LocalDate.now().minusDays(30));
        dpFechaFin.setValue(LocalDate.now());
        buscar();
    }

    private void configurarTabla() {
        colFecha.setCellValueFactory(cellData -> {
            LocalDateTime fecha = cellData.getValue().getFechaRegistro();
            return new javafx.beans.property.SimpleStringProperty(
                    fecha != null ? fecha.format(formatter) : "N/A"
            );
        });
        colEmpleado.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getEmpleadoNombre() + " (" + cellData.getValue().getEmpleadoUsuario() + ")"
                ));
        colRol.setCellValueFactory(new PropertyValueFactory<>("rol"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colAccion.setCellValueFactory(new PropertyValueFactory<>("accion"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colEntidad.setCellValueFactory(cellData -> {
            Auditoria a = cellData.getValue();
            String entidad = a.getEntidadTipo() != null ? a.getEntidadTipo() : "";
            if (a.getEntidadId() != null) {
                entidad += " #" + a.getEntidadId();
            }
            return new javafx.beans.property.SimpleStringProperty(entidad);
        });

        // Listener para mostrar detalles
        tablaAuditoria.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                mostrarDetalles(newVal);
            }
        });
    }

    private void cargarCombos() {
        // Cargar tipos de evento
        List<String> tiposEvento = auditoriaService.obtenerTiposEvento();
        cmbTipoEvento.getItems().clear();
        cmbTipoEvento.getItems().add(""); // Opción "Todos"
        cmbTipoEvento.getItems().addAll(tiposEvento);

        // Cargar categorías
        List<String> categorias = auditoriaService.obtenerCategorias();
        cmbCategoria.getItems().clear();
        cmbCategoria.getItems().add(""); // Opción "Todas"
        cmbCategoria.getItems().addAll(categorias);

        // Cargar empleados
        List<Empleado> empleados = empleadoDAO.obtenerTodos();
        cmbEmpleado.getItems().clear();
        cmbEmpleado.getItems().add(null); // Opción "Todos"
        cmbEmpleado.getItems().addAll(empleados);
    }

    private void configurarEventos() {
        // Permitir búsqueda con Enter
        txtBusqueda.setOnAction(e -> buscar());
    }

    @FXML
    private void buscar() {
        paginaActual = 1;
        ejecutarBusqueda();
    }

    private void ejecutarBusqueda() {
        LocalDateTime fechaInicio = dpFechaInicio.getValue() != null ?
                dpFechaInicio.getValue().atStartOfDay() : null;
        LocalDateTime fechaFin = dpFechaFin.getValue() != null ?
                dpFechaFin.getValue().atTime(23, 59, 59) : null;

        String rol = cmbRol.getValue() != null && !cmbRol.getValue().isEmpty() ?
                cmbRol.getValue() : null;
        String tipoEvento = cmbTipoEvento.getValue() != null && !cmbTipoEvento.getValue().isEmpty() ?
                cmbTipoEvento.getValue() : null;
        String categoria = cmbCategoria.getValue() != null && !cmbCategoria.getValue().isEmpty() ?
                cmbCategoria.getValue() : null;
        Integer empleadoId = cmbEmpleado.getValue() != null ?
                cmbEmpleado.getValue().getId() : null;
        String busquedaTexto = txtBusqueda.getText();

        // Obtener parqueadero del empleado actual si es operario
        Integer parqueaderoId = null;
        Empleado empleadoActual = autenticacionService.getEmpleadoActual();
        if (empleadoActual != null && autenticacionService.esOperario() &&
                empleadoActual.getParqueadero() != null) {
            parqueaderoId = empleadoActual.getParqueadero().getId();
        }

        int offset = (paginaActual - 1) * REGISTROS_POR_PAGINA;
        List<Auditoria> resultados = auditoriaService.buscar(
                fechaInicio, fechaFin, rol, tipoEvento, categoria,
                empleadoId, busquedaTexto, parqueaderoId, offset, REGISTROS_POR_PAGINA
        );

        totalRegistros = auditoriaService.contar(
                fechaInicio, fechaFin, rol, tipoEvento, categoria,
                empleadoId, busquedaTexto, parqueaderoId
        );

        tablaAuditoria.setItems(FXCollections.observableArrayList(resultados));
        actualizarPaginacion();
    }

    private void actualizarPaginacion() {
        int totalPaginas = (int) Math.ceil((double) totalRegistros / REGISTROS_POR_PAGINA);
        lblPagina.setText(String.format("Página %d de %d", paginaActual, totalPaginas > 0 ? totalPaginas : 1));
        lblTotalRegistros.setText(String.format("Total: %d registros", totalRegistros));

        btnAnterior.setDisable(paginaActual <= 1);
        btnSiguiente.setDisable(paginaActual >= totalPaginas || totalPaginas == 0);
    }

    @FXML
    private void paginaAnterior() {
        if (paginaActual > 1) {
            paginaActual--;
            ejecutarBusqueda();
        }
    }

    @FXML
    private void paginaSiguiente() {
        int totalPaginas = (int) Math.ceil((double) totalRegistros / REGISTROS_POR_PAGINA);
        if (paginaActual < totalPaginas) {
            paginaActual++;
            ejecutarBusqueda();
        }
    }

    @FXML
    private void limpiarFiltros() {
        dpFechaInicio.setValue(LocalDate.now().minusDays(30));
        dpFechaFin.setValue(LocalDate.now());
        cmbRol.getSelectionModel().clearSelection();
        cmbTipoEvento.getSelectionModel().clearSelection();
        cmbCategoria.getSelectionModel().clearSelection();
        cmbEmpleado.getSelectionModel().clearSelection();
        txtBusqueda.clear();
        paginaActual = 1;
        ejecutarBusqueda();
    }

    private void mostrarDetalles(Auditoria auditoria) {
        StringBuilder detalles = new StringBuilder();
        detalles.append("=== DETALLES DEL EVENTO ===\n\n");
        detalles.append("ID: ").append(auditoria.getId()).append("\n");
        detalles.append("Fecha/Hora: ").append(
                auditoria.getFechaRegistro() != null ?
                        auditoria.getFechaRegistro().format(formatter) : "N/A"
        ).append("\n");
        detalles.append("Empleado: ").append(auditoria.getEmpleadoNombre())
                .append(" (").append(auditoria.getEmpleadoUsuario()).append(")\n");
        detalles.append("Rol: ").append(auditoria.getRol()).append("\n");
        detalles.append("Categoría: ").append(auditoria.getCategoria()).append("\n");
        detalles.append("Tipo Evento: ").append(auditoria.getTipoEvento()).append("\n");
        detalles.append("Acción: ").append(auditoria.getAccion()).append("\n");
        detalles.append("Descripción: ").append(auditoria.getDescripcion() != null ?
                auditoria.getDescripcion() : "N/A").append("\n");

        if (auditoria.getEntidadTipo() != null) {
            detalles.append("Entidad: ").append(auditoria.getEntidadTipo());
            if (auditoria.getEntidadId() != null) {
                detalles.append(" (ID: ").append(auditoria.getEntidadId()).append(")");
            }
            detalles.append("\n");
        }

        if (auditoria.getDatosAnteriores() != null && !auditoria.getDatosAnteriores().isEmpty()) {
            detalles.append("\n--- Datos Anteriores ---\n");
            detalles.append(auditoria.getDatosAnteriores()).append("\n");
        }

        if (auditoria.getDatosNuevos() != null && !auditoria.getDatosNuevos().isEmpty()) {
            detalles.append("\n--- Datos Nuevos ---\n");
            detalles.append(auditoria.getDatosNuevos()).append("\n");
        }

        if (auditoria.getIpAddress() != null) {
            detalles.append("\nIP Address: ").append(auditoria.getIpAddress()).append("\n");
        }

        txtDetalles.setText(detalles.toString());
    }


    @FXML
    private void exportarPDF() {
        try {
            List<Auditoria> datos = obtenerResultadosParaExportar();
            if (datos == null || datos.isEmpty()) {
                mostrarInfo("No hay datos para exportar", "Ajusta los filtros o realiza una nueva búsqueda.");
                return;
            }

            Window window = tablaAuditoria.getScene() != null ? tablaAuditoria.getScene().getWindow() : null;
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar reporte de auditoría (PDF)");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Archivo PDF (*.pdf)", "*.pdf")
            );
            fileChooser.setInitialFileName("auditoria_" + LocalDate.now() + ".pdf");
            File file = fileChooser.showSaveDialog(window);

            if (file == null) {
                return;
            }

            try (FileOutputStream fos = new FileOutputStream(file)) {
                Document document = new Document();
                PdfWriter.getInstance(document, fos);
                document.open();

                document.add(new Paragraph("Reporte de Auditoría"));
                document.add(new Paragraph("Fecha de generación: " + LocalDateTime.now().format(formatter)));
                document.add(new Paragraph("Total de registros: " + datos.size()));
                document.add(new Paragraph(" "));

                PdfPTable table = new PdfPTable(7);
                table.setWidthPercentage(100);
                table.setWidths(new float[]{2.5f, 3.5f, 2.2f, 2.5f, 3.0f, 5.0f, 3.0f});

                agregarCeldaHeader(table, "Fecha");
                agregarCeldaHeader(table, "Empleado");
                agregarCeldaHeader(table, "Rol");
                agregarCeldaHeader(table, "Categoría");
                agregarCeldaHeader(table, "Acción");
                agregarCeldaHeader(table, "Descripción");
                agregarCeldaHeader(table, "Entidad");

                for (Auditoria a : datos) {
                    table.addCell(valorSeguro(a.getFechaRegistro() != null ? a.getFechaRegistro().format(formatter) : ""));
                    table.addCell(valorSeguro(a.getEmpleadoNombre() + " (" + a.getEmpleadoUsuario() + ")"));
                    table.addCell(valorSeguro(a.getRol()));
                    table.addCell(valorSeguro(a.getCategoria()));
                    table.addCell(valorSeguro(a.getAccion()));
                    table.addCell(valorSeguro(a.getDescripcion()));
                    String entidad = a.getEntidadTipo() != null ? a.getEntidadTipo() : "";
                    if (a.getEntidadId() != null) {
                        entidad += " #" + a.getEntidadId();
                    }
                    table.addCell(valorSeguro(entidad));
                }

                document.add(table);
                document.close();
            }

            mostrarInfo("Exportación completada", "El archivo PDF se guardó correctamente.");
        } catch (IOException | DocumentException e) {
            e.printStackTrace();
            mostrarError("Error al exportar a PDF", "Detalle: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("Error inesperado", "Ocurrió un error al generar el PDF.");
        }
    }

    @FXML
    private void exportarExcel() {
        try {
            List<Auditoria> datos = obtenerResultadosParaExportar();
            if (datos == null || datos.isEmpty()) {
                mostrarInfo("No hay datos para exportar", "Ajusta los filtros o realiza una nueva búsqueda.");
                return;
            }

            Window window = tablaAuditoria.getScene() != null ? tablaAuditoria.getScene().getWindow() : null;
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Guardar reporte de auditoría (Excel)");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Archivo Excel (*.xlsx)", "*.xlsx")
            );
            fileChooser.setInitialFileName("auditoria_" + LocalDate.now() + ".xlsx");
            File file = fileChooser.showSaveDialog(window);

            if (file == null) {
                return;
            }

            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet("Auditoría");

                int rowIndex = 0;

                CellStyle headerStyle = workbook.createCellStyle();
                Font headerFont = workbook.createFont();
                headerFont.setBold(true);
                headerStyle.setFont(headerFont);

                Row headerRow = sheet.createRow(rowIndex++);
                String[] headers = {"Fecha", "Empleado", "Rol", "Categoría", "Acción", "Descripción", "Entidad"};
                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }

                for (Auditoria a : datos) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(a.getFechaRegistro() != null ? a.getFechaRegistro().format(formatter) : "");
                    row.createCell(1).setCellValue(valorSeguro(a.getEmpleadoNombre() + " (" + a.getEmpleadoUsuario() + ")"));
                    row.createCell(2).setCellValue(valorSeguro(a.getRol()));
                    row.createCell(3).setCellValue(valorSeguro(a.getCategoria()));
                    row.createCell(4).setCellValue(valorSeguro(a.getAccion()));
                    row.createCell(5).setCellValue(valorSeguro(a.getDescripcion()));
                    String entidad = a.getEntidadTipo() != null ? a.getEntidadTipo() : "";
                    if (a.getEntidadId() != null) {
                        entidad += " #" + a.getEntidadId();
                    }
                    row.createCell(6).setCellValue(valorSeguro(entidad));
                }

                for (int i = 0; i < headers.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                try (FileOutputStream fos = new FileOutputStream(file)) {
                    workbook.write(fos);
                }
            }

            mostrarInfo("Exportación completada", "El archivo Excel se guardó correctamente.");
        } catch (IOException e) {
            e.printStackTrace();
            mostrarError("Error al exportar a Excel", "Detalle: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("Error inesperado", "Ocurrió un error al generar el Excel.");
        }
    }

    /**
     * Obtiene todos los registros de auditoría que cumplen los filtros actuales,
     * sin paginación, para exportarlos completos.
     */
    private List<Auditoria> obtenerResultadosParaExportar() {
        LocalDateTime fechaInicio = dpFechaInicio.getValue() != null ?
                dpFechaInicio.getValue().atStartOfDay() : null;
        LocalDateTime fechaFin = dpFechaFin.getValue() != null ?
                dpFechaFin.getValue().atTime(23, 59, 59) : null;

        String rol = cmbRol.getValue() != null && !cmbRol.getValue().isEmpty() ?
                cmbRol.getValue() : null;
        String tipoEvento = cmbTipoEvento.getValue() != null && !cmbTipoEvento.getValue().isEmpty() ?
                cmbTipoEvento.getValue() : null;
        String categoria = cmbCategoria.getValue() != null && !cmbCategoria.getValue().isEmpty() ?
                cmbCategoria.getValue() : null;
        Integer empleadoId = cmbEmpleado.getValue() != null ?
                cmbEmpleado.getValue().getId() : null;
        String busquedaTexto = txtBusqueda.getText();

        Integer parqueaderoId = null;
        Empleado empleadoActual = autenticacionService.getEmpleadoActual();
        if (empleadoActual != null && autenticacionService.esOperario() &&
                empleadoActual.getParqueadero() != null) {
            parqueaderoId = empleadoActual.getParqueadero().getId();
        }

        // Si ya calculamos totalRegistros después de una búsqueda, úsalo como límite.
        int limite = totalRegistros > 0 ? totalRegistros : 1000;

        return auditoriaService.buscar(
                fechaInicio, fechaFin, rol, tipoEvento, categoria,
                empleadoId, busquedaTexto, parqueaderoId, 0, limite
        );
    }

    /** Utilidad para evitar valores null en texto */
    private String valorSeguro(String valor) {
        return valor != null ? valor : "";
    }

    /** Crea una celda de encabezado en la tabla PDF */
    private void agregarCeldaHeader(PdfPTable table, String texto) {
        PdfPCell cell = new PdfPCell(new Paragraph(texto));
        cell.setPadding(4f);
        table.addCell(cell);
    }

    private void mostrarError(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void mostrarInfo(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
