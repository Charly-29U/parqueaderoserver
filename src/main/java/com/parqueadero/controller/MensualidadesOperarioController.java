package com.parqueadero.controller;

import com.parqueadero.dao.CupoDAO;
import com.parqueadero.dao.MensualidadDAO;
import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.MensualidadService;
import com.parqueadero.service.TarifaService;
import com.parqueadero.service.TurnoService;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.model.Empleado;
import com.parqueadero.service.CorreoService;
import com.parqueadero.service.FacturaElectronicaService;
import jakarta.mail.MessagingException;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.application.Platform;
import com.lowagie.text.DocumentException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

// ✅ IMPORTS PARA IMPRESIÓN
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.TextArea;

public class MensualidadesOperarioController {

    @FXML private TextField txtPlaca;
    @FXML private TextField txtCorreo;
    @FXML private ComboBox<UsuarioVehiculo.TipoVehiculo> comboTipoVehiculo;
    @FXML private ComboBox<Cupo> comboCupo;
    @FXML private Label lblPrecioMensual;
    @FXML private DatePicker dateInicio;
    @FXML private DatePicker dateFin;
    @FXML private TextField txtValorPagadoMensual;
    @FXML private Label lblCambioMensual;
    @FXML private Button btnRegistrar;
    @FXML private Label lblMensaje;
    @FXML private Button btnFacturaElectronica;

    private final MensualidadDAO mensualidadDAO = new MensualidadDAO();
    private final MensualidadService mensualidadService = MensualidadService.getInstancia();
    private final UsuarioVehiculoDAO usuarioDAO = new UsuarioVehiculoDAO();
    private final CupoDAO cupoDAO = new CupoDAO();
    private final CupoService cupoService = CupoService.getInstancia();
    private final TarifaService tarifaService = TarifaService.getInstancia();
    private final TurnoService turnoService = TurnoService.getInstancia();
    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();
    private CorreoService correoService;
    private FacturaElectronicaService facturaService;

    // Variables para almacenar datos de la última mensualidad registrada
    private String ultimaPlaca;
    private UsuarioVehiculo.TipoVehiculo ultimoTipo;
    private Cupo ultimoCupo;
    private LocalDate ultimoInicio;
    private LocalDate ultimoFin;
    private Double ultimoPrecioMensual;
    private Double ultimoValorPagado;
    private Double ultimoCambio;

    private Double montoMensualActual;

    // --------- Patrón de validación de placa (3 letras y 3 números) ---------
    private static final Pattern PLACA_PATTERN = Pattern.compile("^[A-Z]{3}[0-9]{3}$");

    @FXML
    public void initialize() {
        comboTipoVehiculo.getItems().addAll(UsuarioVehiculo.TipoVehiculo.values());
        cargarCuposDisponibles();
        lblPrecioMensual.setText("Seleccione tipo de vehículo");

        correoService = new CorreoService("servercms0@gmail.com", "gxzh znmt csil pszr");
        facturaService = new FacturaElectronicaService();

        // Botón de factura electrónica
        if (btnFacturaElectronica != null) {
            btnFacturaElectronica.setOnAction(e -> generarYEnviarFacturaElectronica());
            btnFacturaElectronica.setDisable(true);
        }

        comboTipoVehiculo.setOnAction(e -> actualizarPrecioMensual());

        // Cambio automático para mensualidades
        if (txtValorPagadoMensual != null) {
            txtValorPagadoMensual.textProperty().addListener((obs, oldValue, newValue) -> actualizarCambioMensual());
        }

        // ✅ NUEVO: Listener para validar placa y auto-rellenar datos (igual que en EntradaController)
        if (txtPlaca != null) {
            txtPlaca.textProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == null) return;

                // Convertir a mayúsculas automáticamente
                if (!newValue.equals(newValue.toUpperCase())) {
                    txtPlaca.setText(newValue.toUpperCase());
                    return;
                }

                // Limitar a 6 caracteres (3 letras + 3 números)
                if (newValue.length() > 6) {
                    txtPlaca.setText(oldValue);
                    return;
                }

                // Limpiar caracteres raros
                String placaLimpia = newValue.replaceAll("[^A-Z0-9]", "").toUpperCase();
                if (!placaLimpia.equals(newValue)) {
                    txtPlaca.setText(placaLimpia);
                    return;
                }

                // Cuando se completa la placa (6 caracteres), buscar y auto-rellenar
                if (placaLimpia.length() == 6) {
                    buscarYAutoRellenar(placaLimpia);
                }
            });
        }
    }

    private void cargarCuposDisponibles() {
        try {
            // Usar el método que incluye cupos disponibles Y reservados (para poder renovar mensualidades)
            List<Cupo> cupos = cupoService.obtenerDisponiblesYReservados();
            comboCupo.getItems().setAll(cupos);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void actualizarPrecioMensual() {
        UsuarioVehiculo.TipoVehiculo tipo = comboTipoVehiculo.getValue();
        if (tipo == null) {
            lblPrecioMensual.setText("Seleccione tipo de vehículo");
            montoMensualActual = null;
            if (lblCambioMensual != null) {
                lblCambioMensual.setText("");
            }
            return;
        }
        Double precio = tarifaService.obtenerTarifaMensual(tipo);
        if (precio == null) {
            lblPrecioMensual.setText("No configurado en Tarifas");
            montoMensualActual = null;
        } else {
            lblPrecioMensual.setText(String.format("$ %.2f", precio));
            montoMensualActual = precio;
        }

        if (lblCambioMensual != null) {
            lblCambioMensual.setText("");
        }
    }

    /**
     * Calcula y muestra el cambio (o cuánto falta) para el pago de la mensualidad.
     */
    private void actualizarCambioMensual() {
        if (lblCambioMensual == null || txtValorPagadoMensual == null) {
            return;
        }

        lblCambioMensual.setText("");

        if (montoMensualActual == null) {
            return;
        }

        String texto = txtValorPagadoMensual.getText();
        if (texto == null) {
            return;
        }

        texto = texto.trim().replace(",", ".");
        if (texto.isEmpty()) {
            return;
        }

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

    /**
     * ✅ NUEVO
     * Busca un vehículo por placa y auto-rellena los campos si existe.
     * Mismo concepto que en EntradaController, pero adaptado a mensualidades.
     * También busca mensualidad existente para renovar.
     */
    private void buscarYAutoRellenar(String placa) {
        if (placa == null || placa.length() != 6) {
            return;
        }

        try {
            UsuarioVehiculo usuario = usuarioDAO.obtenerPorPlaca(placa);
            if (usuario != null) {
                // Autorellenar correo y tipo de vehículo
                if (txtCorreo != null) {
                    txtCorreo.setText(usuario.getCorreo() != null ? usuario.getCorreo() : "");
                }
                if (comboTipoVehiculo != null && usuario.getTipoVehiculo() != null) {
                    comboTipoVehiculo.setValue(usuario.getTipoVehiculo());
                    // También actualizamos precio cuando el tipo venga de DB
                    actualizarPrecioMensual();
                }

                // Buscar mensualidad existente (activa o vencida) para renovar
                Mensualidad mensualidad = mensualidadDAO.obtenerActivaPorUsuario(usuario.getId());
                if (mensualidad == null) {
                    // Buscar cualquier mensualidad del usuario
                    List<Mensualidad> todas = mensualidadService.listarTodos();
                    for (Mensualidad m : todas) {
                        if (m.getUsuarioId() == usuario.getId()) {
                            mensualidad = m;
                            break;
                        }
                    }
                }

                if (mensualidad != null) {
                    // Cargar datos de la mensualidad para renovar
                    Cupo cupo = cupoDAO.obtenerPorId(mensualidad.getCupoId());
                    if (cupo != null) {
                        comboCupo.setValue(cupo);
                    }

                    // Establecer nuevas fechas (inicio hoy, fin en un mes)
                    LocalDate hoy = LocalDate.now();
                    LocalDate finNuevo = hoy.plusMonths(1);
                    dateInicio.setValue(hoy);
                    dateFin.setValue(finNuevo);

                    // Limpiar valor pagado para ingresar nuevo
                    txtValorPagadoMensual.clear();
                }

                System.out.println("Información del vehículo con placa " + placa + " cargada automáticamente en mensualidades.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void registrarMensualidad() {
        lblMensaje.setText("");

        String placa = txtPlaca.getText() != null
                ? txtPlaca.getText().trim().toUpperCase().replaceAll("[^A-Z0-9]", "")
                : "";
        String correo = txtCorreo.getText() != null ? txtCorreo.getText().trim() : "";
        UsuarioVehiculo.TipoVehiculo tipo = comboTipoVehiculo.getValue();
        Cupo cupo = comboCupo.getValue();
        LocalDate inicio = dateInicio.getValue();
        LocalDate fin = dateFin.getValue();

        // Validar que la fecha de inicio no sea anterior a hoy
        if (inicio.isBefore(LocalDate.now())) {
            mostrarError("La fecha de inicio no puede ser anterior a la fecha actual.");
            return;
        }

        if (placa.isEmpty() || correo.isEmpty() || tipo == null || cupo == null || inicio == null || fin == null) {
            mostrarError("Todos los campos son obligatorios.");
            return;
        }

        if (fin.isBefore(inicio)) {
            mostrarError("La fecha de fin no puede ser anterior a la fecha de inicio.");
            return;
        }

        if (!validarFormatoPlaca(placa)) {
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
            String textoPago = txtValorPagadoMensual.getText() != null
                    ? txtValorPagadoMensual.getText().trim().replace(",", ".")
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

        // Actualizamos label de cambio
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
                // Actualizar datos básicos
                usuario.setTipoVehiculo(tipo);
                usuario.setCorreo(correo);
                usuarioDAO.actualizar(usuario);
            }

            // Verificar si ya existe una mensualidad (activa o vencida) para renovar
            Mensualidad mensualidadExistente = mensualidadDAO.obtenerActivaPorUsuario(usuario.getId());
            if (mensualidadExistente == null) {
                // Buscar cualquier mensualidad del usuario (puede estar vencida)
                List<Mensualidad> todas = mensualidadService.listarTodos();
                for (Mensualidad m : todas) {
                    if (m.getUsuarioId() == usuario.getId()) {
                        mensualidadExistente = m;
                        break;
                    }
                }
            }

            Empleado empleado = autenticacionService.getEmpleadoActual();
            int turnoId = turnoService.obtenerTurnoIdActualObligatorio(empleado);

            if (mensualidadExistente != null) {
                // Renovar mensualidad existente
                boolean estabaVencida = !mensualidadExistente.isActivo() ||
                        (mensualidadExistente.getFechaFin() != null &&
                                mensualidadExistente.getFechaFin().isBefore(LocalDate.now()));

                mensualidadExistente.setFechaInicio(inicio);
                mensualidadExistente.setFechaFin(fin);
                mensualidadExistente.setActivo(true);
                mensualidadExistente.setValorPagado(valorPagado);
                mensualidadExistente.setFechaPago(LocalDateTime.now());
                mensualidadExistente.setTurnoId(turnoId);

                // Si cambió el cupo, liberar el anterior y reservar el nuevo
                if (mensualidadExistente.getCupoId() == null || !mensualidadExistente.getCupoId().equals(cupo.getId())) {
                    if (mensualidadExistente.getCupoId() != null) {
                        cupoDAO.liberarCupo(mensualidadExistente.getCupoId());
                    }
                    cupoDAO.reservarCupo(cupo.getId());
                } else if (estabaVencida) {
                    // Si es el mismo cupo pero estaba vencida, reservarlo nuevamente
                    Cupo cupoActual = cupoDAO.obtenerPorId(cupo.getId());
                    if (cupoActual != null && cupoActual.getEstado() == Cupo.Estado.Libre) {
                        cupoDAO.reservarCupo(cupo.getId());
                    }
                }

                mensualidadExistente.setCupoId(cupo.getId());

                boolean ok = mensualidadDAO.actualizar(mensualidadExistente);
                if (ok) {
                    // Registrar auditoría de renovación (usar la variable ya definida arriba)
                    String datosAnt = String.format("Inicio: %s, Fin: %s, Activo: %s",
                            mensualidadExistente.getFechaInicio() != null ? mensualidadExistente.getFechaInicio().toString() : "N/A",
                            mensualidadExistente.getFechaFin() != null ? mensualidadExistente.getFechaFin().toString() : "N/A",
                            mensualidadExistente.isActivo());
                    String datosNuevos = String.format("Inicio: %s, Fin: %s, Activo: true, Valor: $%.2f",
                            inicio, fin, valorPagado);
                    com.parqueadero.service.AuditoriaService.getInstancia().registrarMensualidad(
                            "RENOVAR",
                            String.format("Mensualidad renovada - Placa: %s, Cupo ID: %d", placa, cupo.getId()),
                            mensualidadExistente.getId(), datosAnt, datosNuevos);

                    mostrarInfo("Mensualidad renovada correctamente para la placa " + placa);
                    double cambio = valorPagado - montoMensualActual;

                    // Guardar datos para factura electrónica
                    guardarDatosMensualidad(placa, tipo, cupo, inicio, fin, montoMensualActual, valorPagado, cambio);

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
                    limpiarFormulario();
                    cargarCuposDisponibles();
                } else {
                    mostrarError("No se pudo renovar la mensualidad.");
                }
            } else {
                // Crear nueva mensualidad
                Mensualidad mensualidad = new Mensualidad();
                mensualidad.setUsuarioId(usuario.getId());
                mensualidad.setCupoId(cupo.getId());
                mensualidad.setFechaInicio(inicio);
                mensualidad.setFechaFin(fin);
                mensualidad.setActivo(true);
                mensualidad.setValorPagado(valorPagado);
                mensualidad.setFechaPago(LocalDateTime.now());
                mensualidad.setTurnoId(turnoId);

                // Usar el servicio que asigna automáticamente el parqueadero_id desde el cupo
                boolean ok = mensualidadService.crear(mensualidad);
                if (ok) {
                    // Marcar cupo como reservado
                    cupoDAO.reservarCupo(cupo.getId());
                    mostrarInfo("Mensualidad registrada correctamente para la placa " + placa);

                    // ✅ NUEVO: calcular cambio y mostrar comprobante
                    double cambio = valorPagado - montoMensualActual;

                    // Guardar datos para factura electrónica
                    guardarDatosMensualidad(placa, tipo, cupo, inicio, fin, montoMensualActual, valorPagado, cambio);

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
                    limpiarFormulario();
                    cargarCuposDisponibles();
                } else {
                    mostrarError("No se pudo registrar la mensualidad. Verifique que el usuario o el cupo no tengan ya mensualidad activa.");
                }
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            mostrarError("Error al registrar/renovar la mensualidad: " + ex.getMessage());
        }
    }

    private void enviarCorreoMensualidad(String correoDestino,
                                         String placa,
                                         Cupo cupo,
                                         LocalDate inicio,
                                         LocalDate fin) {
        if (correoDestino == null || correoDestino.isBlank()) {
            return;
        }

        if (correoService == null) {
            return;
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String fechaInicio = (inicio != null) ? inicio.format(fmt) : "-";
        String fechaFin = (fin != null) ? fin.format(fmt) : "-";
        String cupoTexto = (cupo != null && cupo.getCodigo() != null)
                ? cupo.getCodigo()
                : "Sin asignar";

        Empleado empleado = autenticacionService.getEmpleadoActual();

        String asunto = "Confirmación de mensualidad - Parqueadero";

        String html = """
                <h2>Confirmación de mensualidad</h2>
                <p>Se ha registrado una mensualidad para su vehículo con placa <b>%s</b> en el parqueadero %s.</p>
                <p><b>Cupo asignado:</b> %s</p>
                <p><b>Fecha de inicio:</b> %s</p>
                <p><b>Fecha de vencimiento:</b> %s</p>
                <br>
                <p>Por favor conserve este correo como comprobante de su mensualidad.</p>
                <p>Atentamente,<br>Parqueadero</p>
                """.formatted(placa, empleado.getParqueadero(), cupoTexto, fechaInicio, fechaFin);

        new Thread(() -> {
            try {
                correoService.enviarHtml(correoDestino, asunto, html);
            } catch (MessagingException e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Genera y muestra el comprobante de mensualidad (con opción de imprimir).
     */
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

        Empleado empleado1 = autenticacionService.getEmpleadoActual();
        comprobante.append("Parqueadero: ").append(empleado1.getParqueadero()).append("\n");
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
        ButtonType btnFactura = new ButtonType("Factura Electrónica");
        ButtonType btnCerrar = new ButtonType("Cerrar");
        alert.getButtonTypes().setAll(btnImprimir, btnFactura, btnCerrar);

        alert.showAndWait().ifPresent(buttonType -> {
            if (buttonType == btnImprimir) {
                imprimirComprobante(comprobante.toString());
            } else if (buttonType == btnFactura) {
                generarYEnviarFacturaElectronica();
            }
        });
    }

    /**
     * Mismo método de impresión que usas en SalidaController.
     */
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

    /**
     * Valida el formato de la placa (3 letras y 3 números)
     */
    private boolean validarFormatoPlaca(String placa) {
        if (placa == null || placa.isEmpty()) {
            return false;
        }

        String placaLimpia = placa.replaceAll("[^A-Z0-9]", "").toUpperCase();
        if (placaLimpia.length() != 6) {
            return false;
        }

        return PLACA_PATTERN.matcher(placaLimpia).matches();
    }

    /**
     * Guarda los datos de la mensualidad para poder generar la factura electrónica después
     */
    private void guardarDatosMensualidad(String placa, UsuarioVehiculo.TipoVehiculo tipo, Cupo cupo,
                                         LocalDate inicio, LocalDate fin, double precioMensual,
                                         double valorPagado, double cambio) {
        this.ultimaPlaca = placa;
        this.ultimoTipo = tipo;
        this.ultimoCupo = cupo;
        this.ultimoInicio = inicio;
        this.ultimoFin = fin;
        this.ultimoPrecioMensual = precioMensual;
        this.ultimoValorPagado = valorPagado;
        this.ultimoCambio = cambio;

        // Habilitar botón de factura electrónica
        if (btnFacturaElectronica != null) {
            btnFacturaElectronica.setDisable(false);
        }
    }

    /**
     * Genera y envía la factura electrónica de la mensualidad
     */
    @FXML
    private void generarYEnviarFacturaElectronica() {
        if (ultimaPlaca == null || ultimoTipo == null || ultimoCupo == null ||
                ultimoInicio == null || ultimoFin == null || ultimoPrecioMensual == null ||
                ultimoValorPagado == null || ultimoCambio == null) {
            mostrarError("No hay datos de mensualidad para generar la factura. Registre una mensualidad primero.");
            return;
        }

        try {
            Empleado empleado = autenticacionService.getEmpleadoActual();

            // Obtener correo del usuario
            String correoDestino = txtCorreo.getText() != null ? txtCorreo.getText().trim() : "";
            if (correoDestino.isEmpty()) {
                // Intentar obtener desde la base de datos
                UsuarioVehiculo usuario = usuarioDAO.obtenerPorPlaca(ultimaPlaca);
                if (usuario != null && usuario.getCorreo() != null && !usuario.getCorreo().isBlank()) {
                    correoDestino = usuario.getCorreo();
                }
            }

            if (correoDestino.isEmpty()) {
                mostrarError("No se encontró un correo electrónico. No se puede enviar la factura.");
                return;
            }

            // Generar PDF de factura
            java.io.File facturaPDF = facturaService.generarFacturaMensualidad(
                    ultimaPlaca, ultimoTipo, ultimoCupo, ultimoInicio, ultimoFin,
                    ultimoPrecioMensual, ultimoValorPagado, ultimoCambio, empleado);

            // Crear copias finales para usar en la lambda
            final String correoFinal = correoDestino;
            final java.io.File facturaFinal = facturaPDF;
            final Empleado empleadoFinal = empleado;

            // Enviar por correo en segundo plano
            new Thread(() -> {
                try {
                    String asunto = "Factura Electrónica - Mensualidad de Parqueadero";
                    String html = """
                            <h2>Factura Electrónica de Mensualidad</h2>
                            <p>Estimado cliente,</p>
                            <p>Adjuntamos su factura electrónica correspondiente a la mensualidad del vehículo con placa <b>%s</b>.</p>
                            <p>Por favor conserve este documento como comprobante.</p>
                            <br>
                            <p>Atentamente,<br>Parqueadero %s</p>
                            """.formatted(ultimaPlaca, empleadoFinal.getParqueadero());

                    correoService.enviarConAdjunto(correoFinal, asunto, html, facturaFinal);

                    Platform.runLater(() -> {
                        mostrarInfo("Factura electrónica generada y enviada exitosamente a " + correoFinal);
                    });
                } catch (MessagingException e) {
                    Platform.runLater(() -> {
                        mostrarError("Error al enviar la factura por correo: " + e.getMessage());
                    });
                    e.printStackTrace();
                } finally {
                    // Limpiar archivo temporal después de enviar
                    if (facturaFinal != null && facturaFinal.exists()) {
                        facturaFinal.delete();
                    }
                }
            }).start();

        } catch (IOException | DocumentException e) {
            mostrarError("Error al generar la factura electrónica: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void limpiarFormulario() {
        txtPlaca.clear();
        txtCorreo.clear();
        comboTipoVehiculo.getSelectionModel().clearSelection();
        comboCupo.getSelectionModel().clearSelection();
        dateInicio.setValue(null);
        dateFin.setValue(null);
        txtValorPagadoMensual.clear();
        lblCambioMensual.setText("");
        lblPrecioMensual.setText("Seleccione tipo de vehículo");

        // Limpiar datos de factura y deshabilitar botón
        if (btnFacturaElectronica != null) {
            btnFacturaElectronica.setDisable(true);
        }
        ultimaPlaca = null;
        ultimoTipo = null;
        ultimoCupo = null;
        ultimoInicio = null;
        ultimoFin = null;
        ultimoPrecioMensual = null;
        ultimoValorPagado = null;
        ultimoCambio = null;
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setStyle("-fx-text-fill: #e74c3c;");
        lblMensaje.setText(mensaje);
        Alert alert = new Alert(Alert.AlertType.ERROR, mensaje, ButtonType.OK);
        alert.setHeaderText("Error en registro de mensualidad");
        alert.showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        lblMensaje.setStyle("-fx-text-fill: #27ae60;");
        lblMensaje.setText(mensaje);
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        alert.setHeaderText("Mensualidad registrada");
        alert.showAndWait();
    }
}
