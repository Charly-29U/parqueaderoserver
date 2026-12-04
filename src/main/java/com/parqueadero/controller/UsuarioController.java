package com.parqueadero.controller;

import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Ticket;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.model.Empleado;
import com.parqueadero.service.*;

import com.parqueadero.util.QRCodeGenerator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;

import javax.imageio.ImageIO;
import java.net.URL;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Pattern;


public class UsuarioController implements Initializable {

    @FXML private TableView<UsuarioVehiculo> tablaUsuarios;
    @FXML private TableColumn<UsuarioVehiculo, Integer> colId;
    @FXML private TableColumn<UsuarioVehiculo, String> colPlaca;
    @FXML private TableColumn<UsuarioVehiculo, String> colNombre;
    @FXML private TableColumn<UsuarioVehiculo, String> colTipo;
    @FXML private TableColumn<UsuarioVehiculo, String> colCorreo;

    @FXML private TextField txtId;
    @FXML private TextField txtPlaca;
    @FXML private TextField txtNombre;
    @FXML private ComboBox<UsuarioVehiculo.TipoVehiculo> comboTipo;
    @FXML private TextField txtCorreo;

    // Cupo SOLO para generar tickets
    @FXML private ComboBox<Cupo> cmbCupo;
    @FXML private CheckBox chkGenerarTicket;

    @FXML private Button btnNuevo;
    @FXML private Button btnGuardar;
    @FXML private Button btnEliminar;

    // --------- Patrón de validación de placa (3 letras y 3 números) ---------
    private static final Pattern PLACA_PATTERN = Pattern.compile("^[A-Z]{3}[0-9]{3}$");

    // --------- Servicios ---------
    private CorreoService correoService;
    private Ticket ticketActual;
    private UsuarioVehiculoDAO usuarioVehiculoDAO;

    private final UsuarioVehiculoDAO usuarioDAO = new UsuarioVehiculoDAO();
    private final TicketService ticketService = TicketService.getInstancia();
    private final CupoService cupoService = CupoService.getInstancia();
    private final AutenticacionService autenticacionService = AutenticacionService.getInstancia();
    private final BitacoraAdminService bitacoraAdminService = BitacoraAdminService.getInstancia();

    private ObservableList<UsuarioVehiculo> listaUsuarios;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

        usuarioVehiculoDAO = new UsuarioVehiculoDAO();

        configurarTabla();
        comboTipo.setItems(FXCollections.observableArrayList(UsuarioVehiculo.TipoVehiculo.values()));

        cargarCupos();
        cargarUsuarios();

        tablaUsuarios.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, nuevo) -> {
            if (nuevo != null) llenarFormulario(nuevo);
        });

        // SIN variables de entorno (clave directa aquí mientras pruebas)
        correoService = new CorreoService(
                "servercms0@gmail.com",
                "gxzh znmt csil pszr"
        );

        // 🔹 Listener para validar placa y auto-rellenar datos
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

        btnNuevo.setOnAction(e -> limpiarFormulario());
        btnGuardar.setOnAction(e -> guardar());

        // Eliminar desactivado si así lo necesitan
//        btnEliminar.setDisable(true);
    }

    private void configurarTabla() {
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        colPlaca.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPlaca()));
        colNombre.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNombre()));
        colTipo.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTipoVehiculo().name()));
        colCorreo.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCorreo()));
    }

    private void cargarUsuarios() {
        listaUsuarios = FXCollections.observableArrayList(usuarioDAO.obtenerTodos());
        tablaUsuarios.setItems(listaUsuarios);
    }

    private void cargarCupos() {
        cmbCupo.getItems().clear();
        cmbCupo.getItems().add(null);

        List<Cupo> disponibles = cupoService.obtenerDisponibles();
        if (disponibles != null) cmbCupo.getItems().addAll(disponibles);
    }

    private void llenarFormulario(UsuarioVehiculo u) {
        txtId.setText(String.valueOf(u.getId()));
        txtPlaca.setText(u.getPlaca());
        txtNombre.setText(u.getNombre());
        comboTipo.setValue(u.getTipoVehiculo());
        txtCorreo.setText(u.getCorreo());

        // Cupo NO se guarda en usuarios → siempre se limpia
        cmbCupo.getSelectionModel().clearSelection();
        chkGenerarTicket.setSelected(false);
    }

    private void limpiarFormulario() {
        txtId.clear();
        txtPlaca.clear();
        txtNombre.clear();
        comboTipo.setValue(UsuarioVehiculo.TipoVehiculo.Carro);
        txtCorreo.clear();
        cmbCupo.getSelectionModel().clearSelection();
        chkGenerarTicket.setSelected(false);
        tablaUsuarios.getSelectionModel().clearSelection();
    }

    private void guardar() {

        String placa = txtPlaca.getText().trim().toUpperCase();
        String nombre = txtNombre.getText().trim();
        String correo = txtCorreo.getText().trim();
        UsuarioVehiculo.TipoVehiculo tipo = comboTipo.getValue();

        Cupo cupo = cmbCupo.getValue();
        boolean generarTicket = chkGenerarTicket.isSelected();

        boolean esNuevo = txtId.getText().isEmpty();

        // ----------------------------------------
        // VALIDACIÓN 1 — No permitir crear usuario sin generar ticket
        // ----------------------------------------
        if (esNuevo && !generarTicket) {
            mostrarAlerta(Alert.AlertType.ERROR,
                    "No permitido",
                    "Debes generar un ticket para crear un usuario nuevo.");
            return;
        }

        if (placa.isEmpty() || nombre.isEmpty() || tipo == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos", "Ingresa placa, nombre y tipo.");
            return;
        }

        if (!validarFormatoPlaca(placa)) {
            mostrarAlerta(Alert.AlertType.WARNING, "Formato de placa invalido","La placa debe tener exactamente 3 letras seguidas de 3 números (ejemplo: ABC123).");
            return;
        }

        if (!correo.contains("@")) {
            mostrarAlerta(Alert.AlertType.WARNING, "Formato de correo invalido","Ingrese un correo válido.");
            return;
        }

        try {

            // VALIDAR TODO ANTES DE CREAR O ACTUALIZAR
            if (esNuevo && usuarioDAO.existePlaca(placa)) {
                mostrarAlerta(Alert.AlertType.ERROR, "Placa repetida", "Ya existe un usuario con esa placa.");
                return;
            }

            if (generarTicket && cupo == null) {
                mostrarAlerta(Alert.AlertType.ERROR, "Falta cupo", "Debes seleccionar un cupo para generar ticket.");
                return;
            }

            // SI PASÓ TODAS LAS VALIDACIONES → AHORA SÍ CREAR O ACTUALIZAR
            UsuarioVehiculo usuario = new UsuarioVehiculo();
            if (!esNuevo) usuario.setId(Integer.parseInt(txtId.getText()));

            usuario.setPlaca(placa);
            usuario.setNombre(nombre);
            usuario.setTipoVehiculo(tipo);
            usuario.setCorreo(correo);

            String datosAnteriores = null;
            if (!esNuevo) {
                // Obtener datos anteriores para auditoría
                var usuarioAnterior = usuarioDAO.obtenerPorId(usuario.getId());
                if (usuarioAnterior != null) {
                    datosAnteriores = String.format("Placa: %s, Nombre: %s, Tipo: %s, Correo: %s", 
                        usuarioAnterior.getPlaca(), usuarioAnterior.getNombre(), 
                        usuarioAnterior.getTipoVehiculo(), usuarioAnterior.getCorreo());
                }
            }
            
            if (esNuevo) {
                usuarioDAO.crear(usuario);
                bitacoraAdminService.registrarAccion(
                        "Crear usuario",
                        String.format("Placa %s - Nombre %s", placa, nombre)
                );
                // Registrar en auditoría
                String datosNuevos = String.format("Placa: %s, Nombre: %s, Tipo: %s, Correo: %s", 
                    placa, nombre, tipo, correo);
                com.parqueadero.service.AuditoriaService.getInstancia().registrarUsuario(
                    "CREAR", 
                    String.format("Usuario creado - Placa: %s, Nombre: %s", placa, nombre),
                    usuario.getId(), null, datosNuevos);
            } else {
                usuarioDAO.actualizar(usuario);
                bitacoraAdminService.registrarAccion(
                        "Actualizar usuario",
                        String.format("Placa %s - Nombre %s", placa, nombre)
                );
                // Registrar en auditoría
                String datosNuevos = String.format("Placa: %s, Nombre: %s, Tipo: %s, Correo: %s", 
                    placa, nombre, tipo, correo);
                com.parqueadero.service.AuditoriaService.getInstancia().registrarUsuario(
                    "MODIFICAR", 
                    String.format("Usuario actualizado - Placa: %s, Nombre: %s", placa, nombre),
                    usuario.getId(), datosAnteriores, datosNuevos);
            }


            // ---------------------------------------------------------
            // GENERAR TICKET SI ESTÁ ACTIVADO Y ENVIARLO POR CORREO
            // ---------------------------------------------------------
            if (generarTicket) {

                if (cupo == null) {
                    mostrarAlerta(Alert.AlertType.ERROR, "Falta cupo", "Debes seleccionar un cupo para generar ticket.");
                    return;
                }

                Empleado empleado = autenticacionService.getEmpleadoActual();

                ticketActual = ticketService.registrarEntrada(
                        placa, nombre, tipo, correo,
                        cupo.getId(),
                        empleado.getId()
                );

                bitacoraAdminService.registrarAccion(
                        "Generar ticket",
                        String.format("Ticket %s para placa %s (cupo %s)",
                                ticketActual.getCodigoTicket(),
                                placa,
                                cupo.getCodigo())
                );

                // ---- Generar PNG temporal del QR ----
                java.io.File qrPng = null;
                try {
                    // usamos el mismo QR que mostramos
                    String datosQR = ticketActual.toJson();
                    ImageView qrCode = QRCodeGenerator.generarQRCode(datosQR, 200, 200);

                    WritableImage snapshot = qrCode.snapshot(new SnapshotParameters(), null);
                    java.awt.image.BufferedImage bImg = SwingFXUtils.fromFXImage(snapshot, null);
                    qrPng = Files.createTempFile("qr-" + ticketActual.getCodigoTicket(), ".png").toFile();
                    ImageIO.write(bImg, "png", qrPng);
                    qrPng.deleteOnExit();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    System.out.println("[QR] No se pudo generar/guardar PNG: " + ex.getMessage());
                }
                // ---- Enviar correo INLINE + ADJUNTO en segundo plano ----
                java.io.File finalQrPng = qrPng; // effectively final
                new Thread(() -> {
                    try {
                        TicketConfigService config = TicketConfigService.getInstancia();
                        String mensajePieHtml = "";
                        String mensajeLegalHtml = "";
                        if (config.getMensajePie() != null && !config.getMensajePie().isBlank()) {
                            mensajePieHtml = "<p>" + config.getMensajePie() + "</p>";
                        }
                        if (config.getMensajeLegal() != null && !config.getMensajeLegal().isBlank()) {
                            mensajeLegalHtml = "<p style='font-size:12px;color:#7f8c8d;'>" + config.getMensajeLegal() + "</p>";
                        }
                        String cid = "qr-ticket-" + ticketActual.getCodigoTicket();
                        String html = """
                        <h2>Registro de Ingreso</h2>
                        <p>Hola %s, tu vehículo con placa <b>%s</b> fue registrado en el parqueadero.</p>
                        <p><b>Código de ticket:</b> %s</p>
                        <p><b>Fecha:</b> %s</p>
                        <p><img src="cid:%s" alt="QR del ticket" style="width:200px;height:200px;border:1px solid #ddd;border-radius:8px"/></p>
                        <p>Presenta este QR al salir. También lo adjuntamos como archivo PNG.</p>
                        %s
                        %s
                    """.formatted(
                                nombre,
                                placa,
                                ticketActual.getCodigoTicket(),
                                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                                cid,
                                mensajePieHtml,
                                mensajeLegalHtml
                        );

                        if (finalQrPng != null) {
                            correoService.enviarHtmlConImagenInlineYAdjunto(
                                    correo,
                                    "Registro de parqueadero",
                                    html,
                                    finalQrPng,
                                    cid
                            );
                        } else {
                            // Si no se pudo generar PNG, al menos manda el correo sin imagen
                            correoService.enviarHtml(
                                    correo,
                                    "Registro de parqueadero",
                                    """
                                    <h2>Registro de Ingreso</h2>
                                    <p>Hola %s, tu vehículo con placa <b>%s</b> fue registrado en el parqueadero.</p>
                                    <p><b>Código de ticket:</b> %s</p>
                                    <p><b>Fecha:</b> %s</p>
                                    <p>(No se pudo adjuntar el QR por un error temporal.)</p>
                                    """.formatted(
                                            nombre, placa, ticketActual.getCodigoTicket(),
                                            ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                                    )
                            );
                        }
                        System.out.println("[Email] Enviado a " + correo);
                    } catch (Exception ex) {
                        System.out.println("[Email] Error: " + ex.getMessage());
                        ex.printStackTrace();
                    }
                }).start();

                mostrarAlerta(
                        Alert.AlertType.INFORMATION,
                        "Ticket generado",
                        "Código: " + ticketActual.getCodigoTicket() + "\nEl ticket ha sido enviado al correo."
                );

                cargarCupos();
            }

            mostrarAlerta(Alert.AlertType.INFORMATION,
                    esNuevo ? "Usuario creado" : "Usuario actualizado",
                    "Operación realizada correctamente.");

            cargarUsuarios();
            limpiarFormulario();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    /**
     * Busca un vehículo por placa y auto-rellena los campos si existe
     */
    private void buscarYAutoRellenar(String placa) {
        if (placa == null || placa.length() != 6) {
            return;
        }

        try {
            UsuarioVehiculo usuario = usuarioVehiculoDAO.obtenerPorPlaca(placa);
            if (usuario != null) {
                txtNombre.setText(usuario.getNombre());
                txtCorreo.setText(usuario.getCorreo() != null ? usuario.getCorreo() : "");
                comboTipo.setValue(usuario.getTipoVehiculo());
                System.out.println("Información del vehículo con placa " + placa + " cargada automáticamente.");
            }
        } catch (Exception e) {
            e.printStackTrace();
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

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String msg) {
        Alert a = new Alert(tipo);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}