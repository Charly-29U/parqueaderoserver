package com.parqueadero.controller;

import com.parqueadero.dao.CupoDAO;
import com.parqueadero.dao.MensualidadDAO;
import com.parqueadero.dao.ParqueaderoDAO;
import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.service.CorreoService;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.MensualidadService;
import com.parqueadero.service.TarifaService;
import jakarta.mail.MessagingException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

public class MensualidadesAdminController {

    @FXML private TableView<MensualidadRow> tablaMensualidades;
    @FXML private TableColumn<MensualidadRow, Integer> colId;
    @FXML private TableColumn<MensualidadRow, String> colPlaca;
    @FXML private TableColumn<MensualidadRow, String> colNombre;
    @FXML private TableColumn<MensualidadRow, String> colCupo;
    @FXML private TableColumn<MensualidadRow, String> colFechaInicio;
    @FXML private TableColumn<MensualidadRow, String> colFechaFin;
    @FXML private TableColumn<MensualidadRow, String> colValorPagado;
    @FXML private TableColumn<MensualidadRow, String> colFechaPago;
    @FXML private TableColumn<MensualidadRow, String> colActivo;
    @FXML private ComboBox<Parqueadero> cmbFiltroParqueadero;

    @FXML private TextField txtPlaca;
    @FXML private TextField txtNombre;
    @FXML private ComboBox<UsuarioVehiculo.TipoVehiculo> cmbTipoVehiculo;
    @FXML private TextField txtCorreo;
    @FXML private Label lblPrecioMensual;        // opcional en FXML
    @FXML private ComboBox<Cupo> cmbCupo;
    @FXML private DatePicker dpInicio;
    @FXML private DatePicker dpFin;
    @FXML private TextField txtValorPagado;
    @FXML private Label lblCambioMensual;        // opcional en FXML
    @FXML private CheckBox chkActivo;
    @FXML private Label lblMensaje;

    private final MensualidadDAO mensualidadDAO = new MensualidadDAO();
    private final UsuarioVehiculoDAO usuarioDAO = new UsuarioVehiculoDAO();
    private final CupoDAO cupoDAO = new CupoDAO();
    private final ParqueaderoDAO parqueaderoDAO = new ParqueaderoDAO();
    private final CupoService cupoService = CupoService.getInstancia();
    private final MensualidadService mensualidadService = MensualidadService.getInstancia();
    private final TarifaService tarifaService = TarifaService.getInstancia();
    private CorreoService correoService;
    private Double montoMensualActual;

    private final DateTimeFormatter fmtDate = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final DateTimeFormatter fmtDateTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Patrón placa ABC123
    private static final Pattern PLACA_PATTERN = Pattern.compile("^[A-Z]{3}[0-9]{3}$");

    @FXML
    public void initialize() {
        // columnas
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colPlaca.setCellValueFactory(new PropertyValueFactory<>("placa"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCupo.setCellValueFactory(new PropertyValueFactory<>("cupo"));
        colFechaInicio.setCellValueFactory(new PropertyValueFactory<>("fechaInicio"));
        colFechaFin.setCellValueFactory(new PropertyValueFactory<>("fechaFin"));
        colValorPagado.setCellValueFactory(new PropertyValueFactory<>("valorPagado"));
        colFechaPago.setCellValueFactory(new PropertyValueFactory<>("fechaPago"));
        colActivo.setCellValueFactory(new PropertyValueFactory<>("activo"));

        // correo service
        correoService = new CorreoService("servercms0@gmail.com", "gxzh znmt csil pszr");

        // combos
        cmbTipoVehiculo.getItems().setAll(UsuarioVehiculo.TipoVehiculo.values());
        cargarParqueaderos();
        cargarCupos();
        cargarTabla();
        
        // Listener para filtro por parqueadero
        if (cmbFiltroParqueadero != null) {
            cmbFiltroParqueadero.setOnAction(e -> cargarTabla());
        }

        // cambio de tipo -> precio mensual
        if (cmbTipoVehiculo != null) {
            cmbTipoVehiculo.setOnAction(e -> actualizarPrecioMensual());
        }
        // cambio de valor pagado -> cambio
        if (txtValorPagado != null) {
            txtValorPagado.textProperty().addListener((obs, oldV, newV) -> actualizarCambioMensual());
        }

        // ✅ NUEVO: listener para placa (mayúsculas, longitud, limpiar, autorellenar)
        if (txtPlaca != null) {
            txtPlaca.textProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == null) return;

                // convertir a mayúsculas
                if (!newValue.equals(newValue.toUpperCase())) {
                    txtPlaca.setText(newValue.toUpperCase());
                    return;
                }

                // limitar a 6 caracteres
                if (newValue.length() > 6) {
                    txtPlaca.setText(oldValue);
                    return;
                }

                // limpiar caracteres raros
                String placaLimpia = newValue.replaceAll("[^A-Z0-9]", "").toUpperCase();
                if (!placaLimpia.equals(newValue)) {
                    txtPlaca.setText(placaLimpia);
                    return;
                }

                // cuando completa 6 -> buscar en BD y autorellenar
                if (placaLimpia.length() == 6) {
                    buscarYAutoRellenar(placaLimpia);
                }
            });
        }

        // seleccion en tabla -> cargar al formulario
        tablaMensualidades.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                llenarFormularioDesdeRow(newV);
            }
        });
    }

    private void cargarParqueaderos() {
        if (cmbFiltroParqueadero != null) {
            List<Parqueadero> parqueaderos = parqueaderoDAO.obtenerTodosActivos();
            cmbFiltroParqueadero.getItems().clear();
            cmbFiltroParqueadero.getItems().add(null); // Opción "Todos"
            cmbFiltroParqueadero.getItems().addAll(parqueaderos);
        }
    }

    private void cargarCupos() {
        try {
            // Usar el método que incluye cupos disponibles Y reservados (para poder renovar mensualidades)
            List<Cupo> cupos = cupoService.obtenerDisponiblesYReservados();
            cmbCupo.getItems().setAll(cupos);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void recargar() {
        cargarCupos();
        cargarTabla();
    }

    private void cargarTabla() {
        // Primero verificar y desactivar mensualidades vencidas
        mensualidadService.verificarYDesactivarVencidas();
        
        ObservableList<MensualidadRow> rows = FXCollections.observableArrayList();
        
        // Filtrar por parqueadero si está seleccionado
        Integer parqueaderoId = null;
        if (cmbFiltroParqueadero != null && cmbFiltroParqueadero.getValue() != null) {
            parqueaderoId = cmbFiltroParqueadero.getValue().getId();
        }
        
        List<Mensualidad> lista;
        if (parqueaderoId != null) {
            lista = mensualidadService.listarPorParqueadero(parqueaderoId);
        } else {
            // Usar el servicio que ya filtra según el rol
            lista = mensualidadService.listarTodos();
        }
        
        LocalDate hoy = LocalDate.now();
        
        for (Mensualidad m : lista) {
            UsuarioVehiculo u = usuarioDAO.obtenerPorId(m.getUsuarioId());
            Cupo c = cupoDAO.obtenerPorId(m.getCupoId());

            String placa = u != null ? u.getPlaca() : "—";
            String nombre = u != null ? u.getNombre() : "—";
            String cupoCodigo = c != null ? c.getCodigo() : "—";
            String fin = m.getFechaFin() != null ? m.getFechaFin().format(fmtDate) : "—";
            String inicio = m.getFechaInicio() != null ? m.getFechaInicio().format(fmtDate) : "—";
            String valor = m.getValorPagado() > 0 ? String.format("$ %.2f", m.getValorPagado()) : "—";
            String fechaPago = m.getFechaPago() != null ? m.getFechaPago().format(fmtDateTime) : "—";
            
            // Determinar estado: activa, vencida, o inactiva
            String estado;
            if (!m.isActivo()) {
                estado = "Inactiva";
            } else if (m.getFechaFin() != null && m.getFechaFin().isBefore(hoy)) {
                estado = "VENCIDA";
            } else {
                estado = "Activa";
            }

            rows.add(new MensualidadRow(
                    m.getId(),
                    m.getUsuarioId(),
                    placa,
                    nombre,
                    cupoCodigo,
                    inicio,
                    fin,
                    valor,
                    fechaPago,
                    estado
            ));
        }
        tablaMensualidades.setItems(rows);
    }

    private void llenarFormularioDesdeRow(MensualidadRow row) {
        if (row == null) return;

        // Buscar mensualidad por ID primero, luego por usuario
        Mensualidad m = mensualidadDAO.obtenerPorId(row.getId());
        if (m == null) {
            m = mensualidadDAO.obtenerActivaPorUsuario(row.getUsuarioId());
        }
        if (m == null) {
            // Si no hay activa, buscar cualquier mensualidad del usuario
            List<Mensualidad> todas = mensualidadDAO.listarTodos();
            for (Mensualidad mens : todas) {
                if (mens.getUsuarioId() == row.getUsuarioId()) {
                    m = mens;
                    break;
                }
            }
        }
        if (m == null) return;

        UsuarioVehiculo u = usuarioDAO.obtenerPorId(m.getUsuarioId());
        Cupo c = cupoDAO.obtenerPorId(m.getCupoId());

        txtPlaca.setText(u != null ? u.getPlaca() : "");
        txtNombre.setText(u != null ? u.getNombre() : "");
        cmbTipoVehiculo.setValue(u != null ? u.getTipoVehiculo() : null);
        txtCorreo.setText(u != null ? u.getCorreo() : "");
        cmbCupo.setValue(c);
        dpInicio.setValue(m.getFechaInicio());
        dpFin.setValue(m.getFechaFin());
        txtValorPagado.setText(m.getValorPagado() > 0 ? String.format("%.2f", m.getValorPagado()) : "");
        chkActivo.setSelected(m.isActivo());

        actualizarPrecioMensual();
        actualizarCambioMensual();
    }

    // ========= AUTORELLENADO PLACA (ADMIN) =========

    /**
     * Busca un vehículo por placa y autorellena datos en el formulario de admin.
     */
    private void buscarYAutoRellenar(String placa) {
        if (placa == null || placa.length() != 6) return;

        try {
            UsuarioVehiculo usuario = usuarioDAO.obtenerPorPlaca(placa);
            if (usuario != null) {
                if (txtNombre != null) {
                    txtNombre.setText(usuario.getNombre() != null ? usuario.getNombre() : "");
                }
                if (txtCorreo != null) {
                    txtCorreo.setText(usuario.getCorreo() != null ? usuario.getCorreo() : "");
                }
                if (cmbTipoVehiculo != null && usuario.getTipoVehiculo() != null) {
                    cmbTipoVehiculo.setValue(usuario.getTipoVehiculo());
                    actualizarPrecioMensual();
                }
                System.out.println("MensualidadesAdmin: datos cargados automáticamente para placa " + placa);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ------------- Funciones de Operario integradas -------------

    private void actualizarPrecioMensual() {
        if (cmbTipoVehiculo == null) {
            montoMensualActual = null;
            if (lblPrecioMensual != null) lblPrecioMensual.setText("Seleccione tipo de vehículo");
            if (lblCambioMensual != null) lblCambioMensual.setText("");
            return;
        }

        UsuarioVehiculo.TipoVehiculo tipo = cmbTipoVehiculo.getValue();
        if (tipo == null) {
            if (lblPrecioMensual != null) lblPrecioMensual.setText("Seleccione tipo de vehículo");
            montoMensualActual = null;
            if (lblCambioMensual != null) lblCambioMensual.setText("");
            return;
        }
        Double precio = tarifaService.obtenerTarifaMensual(tipo);
        if (precio == null) {
            if (lblPrecioMensual != null) lblPrecioMensual.setText("No configurado en Tarifas");
            montoMensualActual = null;
        } else {
            if (lblPrecioMensual != null) lblPrecioMensual.setText(String.format("$ %.2f", precio));
            montoMensualActual = precio;
        }
        if (lblCambioMensual != null) lblCambioMensual.setText("");
    }

    private void actualizarCambioMensual() {
        if (lblCambioMensual == null || txtValorPagado == null) {
            return;
        }

        lblCambioMensual.setText("");

        if (montoMensualActual == null) {
            return;
        }

        String texto = txtValorPagado.getText();
        if (texto == null) return;

        texto = texto.trim().replace(",", ".");
        if (texto.isEmpty()) return;

        try {
            double pagado = Double.parseDouble(texto);
            double diferencia = pagado - montoMensualActual;

            if (diferencia < 0) {
                lblCambioMensual.setText(String.format("Faltan $ %.2f", Math.abs(diferencia)));
            } else {
                lblCambioMensual.setText(String.format("Cambio: $ %.2f", diferencia));
            }
        } catch (NumberFormatException e) {
            lblCambioMensual.setText("Valor inválido");
        }
    }

    // ------------- ACCIONES CRUD -------------
    @FXML
    private void nuevo() {
        tablaMensualidades.getSelectionModel().clearSelection();
        txtPlaca.clear();
        txtNombre.clear();
        cmbTipoVehiculo.getSelectionModel().clearSelection();
        txtCorreo.clear();
        cmbCupo.getSelectionModel().clearSelection();
        dpInicio.setValue(null);
        dpFin.setValue(null);
        txtValorPagado.clear();
        chkActivo.setSelected(true);
        lblMensaje.setText("");
        if (lblPrecioMensual != null) lblPrecioMensual.setText("Seleccione tipo de vehículo");
        if (lblCambioMensual != null) lblCambioMensual.setText("");
    }

    @FXML
    private void crear() {
        lblMensaje.setText("");

        // ✅ Normalizar placa (mayúsculas + solo A-Z0-9)
        String placa = txtPlaca.getText() != null
                ? txtPlaca.getText().trim().toUpperCase().replaceAll("[^A-Z0-9]", "")
                : "";
        String correo = txtCorreo.getText() != null ? txtCorreo.getText().trim() : "";
        UsuarioVehiculo.TipoVehiculo tipo = cmbTipoVehiculo.getValue();
        Cupo cupo = cmbCupo.getValue();
        LocalDate inicio = dpInicio.getValue();
        LocalDate fin = dpFin.getValue();

        if (placa.isEmpty() || correo.isEmpty() || tipo == null || cupo == null || inicio == null || fin == null) {
            mostrarError("Todos los campos son obligatorios.");
            return;
        }

        if (fin.isBefore(inicio)) {
            mostrarError("La fecha de fin no puede ser anterior a la fecha de inicio.");
            return;
        }

        if (!validarPlaca(placa)) {
            mostrarError("La placa debe tener exactamente 3 letras seguidas de 3 números (ejemplo: ABC123).");
            return;
        }

        // Validar que el cupo no esté en mantenimiento
        if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
            mostrarError("El cupo está en mantenimiento hasta nuevo aviso.");
            return;
        }

        // Validar valor pagado y calcular cambio
        double valorPagado;
        if (montoMensualActual == null) {
            mostrarError("No hay una tarifa mensual configurada para este tipo de vehículo.");
            return;
        }

        try {
            String textoPago = txtValorPagado.getText() != null
                    ? txtValorPagado.getText().trim().replace(",", ".")
                    : "";
            if (textoPago.isEmpty()) {
                mostrarError("Ingrese el valor que paga el cliente por la mensualidad.");
                return;
            }
            valorPagado = Double.parseDouble(textoPago);
        } catch (NumberFormatException e) {
            mostrarError("El valor pagado de la mensualidad no es válido.");
            return;
        }

        if (valorPagado < 0) {
            mostrarError("El valor pagado no puede ser negativo.");
            return;
        }

        if (valorPagado < montoMensualActual) {
            double faltante = montoMensualActual - valorPagado;
            mostrarError(String.format("El valor pagado es menor al precio mensual (faltan $ %.2f).", faltante));
            return;
        }

        actualizarCambioMensual();

        try {
            // Verificar usuario existente
            UsuarioVehiculo usuario = usuarioDAO.obtenerPorPlaca(placa);
            if (usuario == null && !correo.isEmpty()) {
                usuario = usuarioDAO.obtenerPorCorreo(correo);
            }

            if (usuario == null) {
                usuario = new UsuarioVehiculo();
                usuario.setPlaca(placa);
                usuario.setNombre("Usuario mensualidad");
                usuario.setTipoVehiculo(tipo);
                usuario.setCorreo(correo);
                usuarioDAO.crear(usuario);
            } else {
                usuario.setTipoVehiculo(tipo);
                usuario.setCorreo(correo);
                // si quisieras pisar nombre desde admin:
                if (txtNombre != null && !txtNombre.getText().isBlank()) {
                    usuario.setNombre(txtNombre.getText().trim());
                }
                usuarioDAO.actualizar(usuario);
            }

            // Crear mensualidad
            Mensualidad mensualidad = new Mensualidad();
            mensualidad.setUsuarioId(usuario.getId());
            mensualidad.setCupoId(cupo.getId());
            mensualidad.setFechaInicio(inicio);
            mensualidad.setFechaFin(fin);
            mensualidad.setActivo(true);
            mensualidad.setValorPagado(valorPagado);
            mensualidad.setFechaPago(LocalDateTime.now());

            // Usar el servicio que asigna automáticamente el parqueadero_id desde el cupo
            boolean ok = mensualidadService.crear(mensualidad);
            if (ok) {
                cupoDAO.reservarCupo(cupo.getId());
                mostrarInfo("Mensualidad registrada correctamente para la placa " + placa);

                double cambio = valorPagado - montoMensualActual;
                mostrarComprobanteMensualidad(
                        placa,
                        tipo,
                        cupo,
                        inicio,
                        fin,
                        montoMensualActual,
                        valorPagado,
                        cambio
                );

                enviarCorreoMensualidad(correo, placa, cupo, inicio, fin);
                nuevo();
                cargarCupos();
                cargarTabla();
            } else {
                mostrarError("No se pudo registrar la mensualidad. Verifique que el usuario o el cupo no tengan ya mensualidad activa.");
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            mostrarError("Error al registrar la mensualidad: " + ex.getMessage());
        }
    }

    @FXML
    private void actualizar() {
        MensualidadRow sel = tablaMensualidades.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarError("Seleccione una mensualidad para actualizar.");
            return;
        }

        try {
            // Buscar mensualidad por ID primero, luego por usuario (puede estar vencida)
            Mensualidad m = mensualidadDAO.obtenerPorId(sel.getId());
            if (m == null) {
                m = mensualidadDAO.obtenerActivaPorUsuario(sel.getUsuarioId());
            }
            if (m == null) {
                // Si no hay activa, buscar cualquier mensualidad del usuario
                List<Mensualidad> todas = mensualidadDAO.listarTodos();
                for (Mensualidad mens : todas) {
                    if (mens.getUsuarioId() == sel.getUsuarioId()) {
                        m = mens;
                        break;
                    }
                }
            }
            if (m == null) {
                mostrarError("Mensualidad no encontrada.");
                return;
            }

            // ✅ Normalizar placa
            String placa = txtPlaca.getText() != null
                    ? txtPlaca.getText().trim().toUpperCase().replaceAll("[^A-Z0-9]", "")
                    : "";
            String correo = txtCorreo.getText() != null ? txtCorreo.getText().trim() : "";
            UsuarioVehiculo.TipoVehiculo tipo = cmbTipoVehiculo.getValue();
            Cupo cupo = cmbCupo.getValue();
            LocalDate inicio = dpInicio.getValue();
            LocalDate fin = dpFin.getValue();

            if (placa.isEmpty() || correo.isEmpty() || tipo == null || cupo == null || inicio == null || fin == null) {
                mostrarError("Todos los campos son obligatorios.");
                return;
            }
            if (!validarPlaca(placa)) {
                mostrarError("Placa inválida.");
                return;
            }
            if (fin.isBefore(inicio)) {
                mostrarError("Fecha fin anterior a inicio.");
                return;
            }
            // Validar que el cupo no esté en mantenimiento
            if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
                mostrarError("El cupo está en mantenimiento hasta nuevo aviso.");
                return;
            }

            UsuarioVehiculo usuario = usuarioDAO.obtenerPorPlaca(placa);
            if (usuario == null) {
                usuario = usuarioDAO.obtenerPorCorreo(correo);
            }
            if (usuario == null) {
                usuario = new UsuarioVehiculo();
                usuario.setPlaca(placa);
                usuario.setNombre(txtNombre.getText() == null || txtNombre.getText().isBlank()
                        ? "Usuario mensualidad" : txtNombre.getText());
                usuario.setTipoVehiculo(tipo);
                usuario.setCorreo(correo);
                usuarioDAO.crear(usuario);
            } else {
                usuario.setPlaca(placa);
                usuario.setNombre(txtNombre.getText() == null || txtNombre.getText().isBlank()
                        ? usuario.getNombre() : txtNombre.getText());
                usuario.setTipoVehiculo(tipo);
                usuario.setCorreo(correo);
                usuarioDAO.actualizar(usuario);
            }

            // Verificar si el cupo cambió o si la mensualidad estaba vencida
            boolean cupoCambio = (m.getCupoId() == null || !m.getCupoId().equals(cupo.getId()));
            boolean estabaVencida = !m.isActivo() || (m.getFechaFin() != null && m.getFechaFin().isBefore(LocalDate.now()));
            
            if (cupoCambio) {
                // Si cambió el cupo, liberar el anterior y reservar el nuevo
                if (m.getCupoId() != null) {
                    cupoDAO.liberarCupo(m.getCupoId());
                }
                cupoDAO.reservarCupo(cupo.getId());
            } else if (estabaVencida) {
                // Si es el mismo cupo pero estaba vencida, reservarlo nuevamente
                // Verificar el estado actual del cupo
                Cupo cupoActual = cupoDAO.obtenerPorId(cupo.getId());
                if (cupoActual != null && cupoActual.getEstado() == Cupo.Estado.Libre) {
                    cupoDAO.reservarCupo(cupo.getId());
                }
            }

            m.setUsuarioId(usuario.getId());
            m.setCupoId(cupo.getId());
            m.setFechaInicio(inicio);
            m.setFechaFin(fin);
            m.setActivo(chkActivo.isSelected());
            double valor = 0;
            if (txtValorPagado.getText() != null && !txtValorPagado.getText().isBlank()) {
                valor = Double.parseDouble(txtValorPagado.getText().trim().replace(",", "."));
            }
            m.setValorPagado(valor);
            m.setFechaPago(LocalDateTime.now());

            boolean ok = mensualidadDAO.actualizar(m);
            if (ok) {
                // Registrar auditoría de actualización/renovación (usar la variable ya definida arriba)
                String accionAudit = estabaVencida ? "RENOVAR" : "MODIFICAR";
                String datosAnt = String.format("Inicio: %s, Fin: %s, Activo: %s, Valor: $%.2f", 
                    m.getFechaInicio() != null ? m.getFechaInicio().toString() : "N/A",
                    m.getFechaFin() != null ? m.getFechaFin().toString() : "N/A",
                    m.isActivo(), m.getValorPagado());
                String datosNuevos = String.format("Inicio: %s, Fin: %s, Activo: %s, Valor: $%.2f", 
                    inicio, fin, chkActivo.isSelected(), valor);
                com.parqueadero.service.AuditoriaService.getInstancia().registrarMensualidad(
                    accionAudit, 
                    String.format("Mensualidad %s - Usuario ID: %d, Cupo ID: %d", 
                        estabaVencida ? "renovada" : "actualizada", usuario.getId(), cupo.getId()),
                    m.getId(), datosAnt, datosNuevos);
                
                mostrarInfo("Mensualidad actualizada.");
                cargarTabla();
                nuevo();
            } else {
                mostrarError("No se pudo actualizar mensualidad.");
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            mostrarError("Error actualizando: " + ex.getMessage());
        }
    }

    @FXML
    private void eliminar() {
        MensualidadRow sel = tablaMensualidades.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarError("Seleccione una mensualidad para eliminar.");
            return;
        }

        Alert conf = new Alert(Alert.AlertType.CONFIRMATION, "¿Eliminar mensualidad seleccionada?", ButtonType.YES, ButtonType.NO);
        conf.setHeaderText("Confirmar eliminación");
        conf.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                try {
                    Mensualidad m = mensualidadDAO.obtenerActivaPorUsuario(sel.getUsuarioId());
                    if (m == null) {
                        mostrarError("Mensualidad no encontrada.");
                        return;
                    }

                    boolean ok = mensualidadDAO.desactivar(m.getId());
                    if (ok) {
                        if (m.getCupoId() != null) {
                            cupoDAO.liberarCupo(m.getCupoId());
                        }
                        mostrarInfo("Mensualidad eliminada.");
                        cargarTabla();
                        nuevo();
                    } else {
                        mostrarError("No se pudo eliminar mensualidad.");
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    mostrarError("Error eliminando: " + ex.getMessage());
                }
            }
        });
    }

    @FXML
    private void renovar() {
        MensualidadRow sel = tablaMensualidades.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarError("Seleccione una mensualidad para renovar.");
            return;
        }

        try {
            // Buscar la mensualidad (puede estar vencida)
            Mensualidad mensualidad = mensualidadDAO.obtenerPorId(sel.getId());
            if (mensualidad == null) {
                // Si no se encuentra por ID, buscar por usuario
                mensualidad = mensualidadDAO.obtenerActivaPorUsuario(sel.getUsuarioId());
                if (mensualidad == null) {
                    // Buscar cualquier mensualidad del usuario
                    List<Mensualidad> todas = mensualidadDAO.listarTodos();
                    for (Mensualidad m : todas) {
                        if (m.getUsuarioId() == sel.getUsuarioId()) {
                            mensualidad = m;
                            break;
                        }
                    }
                }
            }

            if (mensualidad == null) {
                mostrarError("No se encontró la mensualidad para renovar.");
                return;
            }

            // Cargar datos en el formulario
            UsuarioVehiculo u = usuarioDAO.obtenerPorId(mensualidad.getUsuarioId());
            Cupo c = cupoDAO.obtenerPorId(mensualidad.getCupoId());

            txtPlaca.setText(u != null ? u.getPlaca() : "");
            txtNombre.setText(u != null ? u.getNombre() : "");
            cmbTipoVehiculo.setValue(u != null ? u.getTipoVehiculo() : null);
            txtCorreo.setText(u != null ? u.getCorreo() : "");
            cmbCupo.setValue(c);

            // Establecer nuevas fechas (inicio hoy, fin en un mes)
            LocalDate hoy = LocalDate.now();
            LocalDate finNuevo = hoy.plusMonths(1);
            dpInicio.setValue(hoy);
            dpFin.setValue(finNuevo);

            // Limpiar valor pagado para ingresar nuevo
            txtValorPagado.clear();
            chkActivo.setSelected(true);

            actualizarPrecioMensual();
            actualizarCambioMensual();

            mostrarInfo("Formulario listo para renovar. Complete los datos y haga clic en 'Actualizar' o use el botón 'Renovar' nuevamente después de completar.");
        } catch (Exception ex) {
            ex.printStackTrace();
            mostrarError("Error al cargar datos para renovación: " + ex.getMessage());
        }
    }

    // ---------- correo / comprobante / impresión ----------
    private void enviarCorreoMensualidad(String correoDestino,
                                         String placa,
                                         Cupo cupo,
                                         LocalDate inicio,
                                         LocalDate fin) {
        if (correoDestino == null || correoDestino.isBlank()) return;
        if (correoService == null) return;

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String fechaInicio = (inicio != null) ? inicio.format(fmt) : "-";
        String fechaFin = (fin != null) ? fin.format(fmt) : "-";
        String cupoTexto = (cupo != null && cupo.getCodigo() != null) ? cupo.getCodigo() : "Sin asignar";

        String asunto = "Confirmación de mensualidad - Parqueadero";

        String html = """
                <h2>Confirmación de mensualidad</h2>
                <p>Se ha registrado una mensualidad para su vehículo con placa <b>%s</b>.</p>
                <p><b>Cupo asignado:</b> %s</p>
                <p><b>Fecha de inicio:</b> %s</p>
                <p><b>Fecha de vencimiento:</b> %s</p>
                <br>
                <p>Por favor conserve este correo como comprobante de su mensualidad.</p>
                <p>Atentamente,<br>Parqueadero</p>
                """.formatted(placa, cupoTexto, fechaInicio, fechaFin);

        new Thread(() -> {
            try {
                correoService.enviarHtml(correoDestino, asunto, html);
            } catch (MessagingException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void mostrarComprobanteMensualidad(String placa,
                                               UsuarioVehiculo.TipoVehiculo tipo,
                                               Cupo cupo,
                                               LocalDate inicio,
                                               LocalDate fin,
                                               double precioMensual,
                                               double valorPagado,
                                               double cambio) {

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String fechaInicio = (inicio != null) ? inicio.format(fmt) : "-";
        String fechaFin = (fin != null) ? fin.format(fmt) : "-";
        String cupoCodigo = (cupo != null && cupo.getCodigo() != null) ? cupo.getCodigo() : "Sin asignar";

        StringBuilder comprobante = new StringBuilder();
        comprobante.append("=====================================\n");
        comprobante.append("       COMPROBANTE MENSUALIDAD       \n");
        comprobante.append("=====================================\n\n");

        comprobante.append("Placa             : ").append(placa).append("\n");
        comprobante.append("Tipo Vehículo     : ").append(tipo).append("\n");
        comprobante.append("Cupo Asignado     : ").append(cupoCodigo).append("\n\n");

        comprobante.append("Fecha Inicio      : ").append(fechaInicio).append("\n");
        comprobante.append("Fecha Fin         : ").append(fechaFin).append("\n\n");

        comprobante.append("----------- DETALLE DEL PAGO -----------\n");
        comprobante.append("Precio Mensual    : $").append(String.format("%.2f", precioMensual)).append("\n");
        comprobante.append("Valor Pagado      : $").append(String.format("%.2f", valorPagado)).append("\n");
        comprobante.append("Cambio Devuelto   : $").append(String.format("%.2f", cambio)).append("\n");
        comprobante.append("----------------------------------------\n\n");

        comprobante.append("=====================================\n");
        comprobante.append("     ¡Gracias por preferirnos!       \n");
        comprobante.append("=====================================\n");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Mensualidad registrada");
        alert.setHeaderText("Comprobante de Mensualidad");
        alert.setContentText(comprobante.toString());

        ButtonType btnImprimir = new ButtonType("Imprimir");
        ButtonType btnCerrar = new ButtonType("Cerrar");
        alert.getButtonTypes().setAll(btnImprimir, btnCerrar);

        alert.showAndWait().ifPresent(buttonType -> {
            if (buttonType == btnImprimir) {
                imprimirComprobante(comprobante.toString());
            }
        });
    }

    private void imprimirComprobante(String contenido) {
        try {
            PrinterJob printerJob = PrinterJob.createPrinterJob();
            if (printerJob != null) {
                TextArea comprobanteContent = new TextArea();
                comprobanteContent.setText(contenido);
                comprobanteContent.setWrapText(true);
                comprobanteContent.setEditable(false);

                Stage printStage = new Stage();
                Scene scene = new Scene(comprobanteContent, 400, 600);
                printStage.setScene(scene);

                boolean mostrarDialogo = printerJob.showPrintDialog(printStage.getOwner());
                if (mostrarDialogo) {
                    boolean impreso = printerJob.printPage(comprobanteContent);
                    if (impreso) {
                        printerJob.endJob();
                        mostrarInfo("Comprobante impreso exitosamente");
                    } else {
                        mostrarError("Error al imprimir el comprobante");
                    }
                }
            } else {
                mostrarError("No se encontró una impresora disponible");
            }
        } catch (Exception e) {
            mostrarError("Error al imprimir: " + e.getMessage());
        }
    }

    // ---------- helpers ----------
    private boolean validarPlaca(String placa) {
        if (placa == null) return false;
        String clean = placa.replaceAll("[^A-Z0-9]", "").toUpperCase();
        return clean.length() == 6 && PLACA_PATTERN.matcher(clean).matches();
    }

    private void mostrarError(String msg) {
        lblMensaje.setStyle("-fx-text-fill: #e74c3c;");
        lblMensaje.setText(msg);
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Error");
        a.showAndWait();
    }

    private void mostrarInfo(String msg) {
        lblMensaje.setStyle("-fx-text-fill: #27ae60;");
        lblMensaje.setText(msg);
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText("Información");
        a.showAndWait();
    }

    // ---------- row DTO ----------
    public static class MensualidadRow {
        private final int id;         // id mensualidad
        private final int usuarioId;  // id usuario
        private final String placa;
        private final String nombre;
        private final String cupo;
        private final String fechaInicio;
        private final String fechaFin;
        private final String valorPagado;
        private final String fechaPago;
        private final String activo;

        public MensualidadRow(int id, int usuarioId, String placa, String nombre, String cupo,
                              String fechaInicio, String fechaFin, String valorPagado,
                              String fechaPago, String activo) {
            this.id = id;
            this.usuarioId = usuarioId;
            this.placa = placa;
            this.nombre = nombre;
            this.cupo = cupo;
            this.fechaInicio = fechaInicio;
            this.fechaFin = fechaFin;
            this.valorPagado = valorPagado;
            this.fechaPago = fechaPago;
            this.activo = activo;
        }

        public int getId() { return id; }
        public int getUsuarioId() { return usuarioId; }
        public String getPlaca() { return placa; }
        public String getNombre() { return nombre; }
        public String getCupo() { return cupo; }
        public String getFechaInicio() { return fechaInicio; }
        public String getFechaFin() { return fechaFin; }
        public String getValorPagado() { return valorPagado; }
        public String getFechaPago() { return fechaPago; }
        public String getActivo() { return activo; }
    }
}
