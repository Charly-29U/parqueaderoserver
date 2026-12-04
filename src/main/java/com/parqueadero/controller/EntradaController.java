package com.parqueadero.controller;

import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Ticket;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CorreoService;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.TicketService;
import com.parqueadero.service.TicketConfigService;
import com.parqueadero.util.CameraDialog;
import com.parqueadero.util.QRCodeGenerator;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.net.URL;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class EntradaController implements Initializable {

    // --------- FXML ---------
    @FXML private TextField txtPlaca;
    @FXML private TextField txtNombre;
    @FXML private TextField txtCorreo; // actualizado
    @FXML private ComboBox<UsuarioVehiculo.TipoVehiculo> cmbTipoVehiculo;
    @FXML private ComboBox<Cupo> cmbCupo;
    @FXML private CheckBox chkCupoAutomatico;
    @FXML private Button btnRegistrarEntrada;
    @FXML private Label lblCapacidad;
    @FXML private VBox vboxQR;

    // --------- Servicios ---------
    private TicketService ticketService;
    private CupoService cupoService;
    private AutenticacionService autenticacionService;
    private CorreoService correoService;
    private UsuarioVehiculoDAO usuarioVehiculoDAO;

    // --------- Estado ---------
    private Ticket ticketActual;

    // --------- Patrón de validación de placa (3 letras y 3 números) ---------
    private static final Pattern PLACA_PATTERN = Pattern.compile("^[A-Z]{3}[0-9]{3}$");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ticketService = TicketService.getInstancia();
        cupoService = CupoService.getInstancia();
        autenticacionService = AutenticacionService.getInstancia();
        usuarioVehiculoDAO = new UsuarioVehiculoDAO();

        // SIN variables de entorno (clave directa aquí mientras pruebas)
        correoService = new CorreoService(
                "servercms0@gmail.com",
                "gxzh znmt csil pszr"
        );

        cmbTipoVehiculo.getItems().addAll(
                UsuarioVehiculo.TipoVehiculo.Carro,
                UsuarioVehiculo.TipoVehiculo.Moto,
                UsuarioVehiculo.TipoVehiculo.Bicicleta
        );
        cmbTipoVehiculo.setValue(UsuarioVehiculo.TipoVehiculo.Carro);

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

        cargarCupos();
        actualizarCapacidad();
        // El FXML tiene onAction="#registrarEntrada"
    }

    private void cargarCupos() {
        cmbCupo.getItems().clear();
        cmbCupo.getItems().add(null);
        cmbCupo.getItems().addAll(cupoService.obtenerDisponibles());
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
                cmbTipoVehiculo.setValue(usuario.getTipoVehiculo());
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

    @FXML
    private void registrarEntrada() {
        // Limpieza y normalización de la placa
        String placa = txtPlaca.getText().trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        String nombre = txtNombre.getText().trim();
        String correo = txtCorreo.getText().trim();
        UsuarioVehiculo.TipoVehiculo tipoVehiculo = cmbTipoVehiculo.getValue();
        Cupo cupo = cmbCupo.getValue();

        // 🔹 Asignación automática de cupo si no se eligió uno y el check está marcado
        if (cupo == null && chkCupoAutomatico != null && chkCupoAutomatico.isSelected()) {
            java.util.List<Cupo> disponibles = cupoService.obtenerDisponibles();
            if (disponibles.isEmpty()) {
                mostrarError("No hay cupos disponibles para asignar automáticamente.");
                return;
            }
            cupo = disponibles.get(0);
        }

        // 🔹 Validar que el cupo no esté en mantenimiento
        if (cupo != null) {
            if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
                mostrarError("El cupo está en mantenimiento hasta nuevo aviso.");
                return;
            }
        }

        Integer cupoId = (cupo != null) ? cupo.getId() : null;

        // 🔹 Validaciones mejoradas
        if (placa.isEmpty()) {
            mostrarError("Por favor ingrese la placa del vehículo.");
            return;
        }

        if (!validarFormatoPlaca(placa)) {
            mostrarError("La placa debe tener exactamente 3 letras seguidas de 3 números (ejemplo: ABC123).");
            return;
        }

        if (nombre.isEmpty()) {
            mostrarError("Por favor complete la placa y el nombre.");
            return;
        }
        if (tipoVehiculo == null) {
            mostrarError("Por favor seleccione el tipo de vehículo.");
            return;
        }
        if (!correo.contains("@")) {
            mostrarError("Ingrese un correo válido.");
            return;
        }

        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado == null) {
            mostrarError("No hay sesión activa.");
            return;
        }

        try {
            ticketActual = ticketService.registrarEntrada(
                    placa, nombre, tipoVehiculo, correo, cupoId, empleado.getId()
            );

            mostrarTicket();
            actualizarCapacidad();

            // ---- Generar PNG temporal del QR ----
            java.io.File qrPng = null;
            try {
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
            String nombreFinal = nombre;
            String correoFinal = correo;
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

                    String htmlConQr = """
                        <h2>Registro de Ingreso</h2>
                        <p>Hola %s, tu vehículo con placa <b>%s</b> fue registrado en el parqueadero.</p>
                        <p><b>Código de ticket:</b> %s</p>
                        <p><b>Fecha:</b> %s</p>
                        <p><img src="cid:%s" alt="QR del ticket" style="width:200px;height:200px;border:1px solid #ddd;border-radius:8px"/></p>
                        <p>Presenta este QR al salir. También lo adjuntamos como archivo PNG.</p>
                        %s
                        %s
                    """.formatted(
                            nombreFinal,
                            placa,
                            ticketActual.getCodigoTicket(),
                            ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                            cid,
                            mensajePieHtml,
                            mensajeLegalHtml
                    );

                    String htmlSinQr = """
                                <h2>Registro de Ingreso</h2>
                                <p>Hola %s, tu vehículo con placa <b>%s</b> fue registrado en el parqueadero.</p>
                                <p><b>Código de ticket:</b> %s</p>
                                <p><b>Fecha:</b> %s</p>
                                %s
                                %s
                                <p>(No se pudo adjuntar el QR por un error temporal.)</p>
                                """.formatted(
                            nombreFinal, placa, ticketActual.getCodigoTicket(),
                            ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                            mensajePieHtml,
                            mensajeLegalHtml
                    );

                    if (finalQrPng != null && finalQrPng.exists()) {
                        correoService.enviarHtmlConImagenInlineYAdjunto(
                                correoFinal,
                                "Registro de parqueadero",
                                htmlConQr,
                                finalQrPng,
                                cid
                        );
                    } else {
                        correoService.enviarHtml(
                                correoFinal,
                                "Registro de parqueadero",
                                htmlSinQr
                        );
                    }
                    System.out.println("[Email] Enviado a " + correoFinal);
                } catch (Exception ex) {
                    System.out.println("[Email] Error: " + ex.getMessage());
                    ex.printStackTrace();
                }
            }).start();

            limpiarFormulario();

        } catch (Exception e) {
            mostrarError("No se pudo registrar la entrada: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void mostrarTicket() {
        if (ticketActual == null) return;
        vboxQR.getChildren().clear();

        String datosQR = ticketActual.toJson();
        ImageView qrCode = QRCodeGenerator.generarQRCode(datosQR, 200, 200);
        if (qrCode == null) {
            mostrarError("No se pudo generar el código QR.");
            return;
        }

        Label lblTitulo = new Label("TICKET DE ENTRADA");
        lblTitulo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label lblCodigo = new Label("Código: " + ticketActual.getCodigoTicket());
        Label lblPlaca = new Label("Placa: " + ticketActual.getPlaca());
        Label lblFecha = new Label("Fecha: " + ticketActual.getFechaEntrada()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));

        vboxQR.getChildren().addAll(lblTitulo, qrCode, lblCodigo, lblPlaca, lblFecha);

        if (ticketActual.getCupoId() != null) {
            Cupo cupo = cupoService.obtenerPorId(ticketActual.getCupoId());
            if (cupo != null) {
                Label lblCupo = new Label("Cupo: " + cupo.getCodigo());
                vboxQR.getChildren().add(lblCupo);
            }
        }

        Button btnImprimir = new Button("Imprimir Ticket");
        btnImprimir.setOnAction(e -> imprimirTicket());
        vboxQR.getChildren().add(btnImprimir);

        mostrarInfo("Entrada registrado exitosamente.");
    }

    private void imprimirTicket() {
        if (ticketActual == null) return;
        try {
            PrinterJob printerJob = PrinterJob.createPrinterJob();
            if (printerJob != null && printerJob.showPrintDialog(vboxQR.getScene().getWindow())) {
                boolean ok = printerJob.printPage(vboxQR);
                if (ok) printerJob.endJob();

                Stage stage = new Stage();
                TextArea ta = new TextArea(obtenerContenidoTicket());
                ta.setEditable(false);
                stage.setScene(new Scene(ta, 380, 500));
                stage.setTitle("Vista previa ticket de texto");
                stage.show();
            }
        } catch (Exception e) {
            mostrarError("Error al imprimir: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String obtenerContenidoTicket() {
        StringBuilder contenido = new StringBuilder();

        TicketConfigService config = TicketConfigService.getInstancia();

        contenido.append("================================\n");
        // Encabezado del ticket: puedes cambiarlo luego si quieres hacerlo configurable también
        contenido.append("     PARQUEADERO - TICKET       \n");
        contenido.append("================================\n\n");
        contenido.append("Código: ").append(ticketActual.getCodigoTicket()).append("\n");
        contenido.append("Placa: ").append(ticketActual.getPlaca()).append("\n");
        contenido.append("Fecha Entrada: ").append(
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n");

        if (ticketActual.getCupoId() != null) {
            Cupo cupo = cupoService.obtenerPorId(ticketActual.getCupoId());
            if (cupo != null) {
                contenido.append("Cupo: ").append(cupo.getCodigo()).append("\n");
            }
        }

        contenido.append("\n================================\n");
        contenido.append("Escanee este código QR al salir\n");
        contenido.append("================================\n");

        if (config.getMensajePie() != null && !config.getMensajePie().isBlank()) {
            contenido.append(config.getMensajePie()).append("\n");
        }

        if (config.getMensajeLegal() != null && !config.getMensajeLegal().isBlank()) {
            contenido.append("\n").append(config.getMensajeLegal()).append("\n");
        }

        return contenido.toString();
    }

    private void actualizarCapacidad() {
        int disponibles = cupoService.getCantidadDisponibles();
        int total = cupoService.getCantidadTotal();
        int ocupados = cupoService.getCantidadOcupados();
        lblCapacidad.setText(String.format("Cupos: %d disponibles / %d ocupados / %d total",
                disponibles, ocupados, total));
    }

    /**
     * (Opcional) botón para escanear placa desde cámara,
     * si tienes un botón en el FXML con onAction="#escanearPlaca".
     */
    @FXML
    private void escanearPlaca() {
        try {
            CameraDialog dialog = new CameraDialog("PLACA", (placaDetectada) -> {
                if (placaDetectada != null && !placaDetectada.isEmpty()) {
                    String placaLimpia = placaDetectada.replaceAll("[^A-Z0-9]", "").toUpperCase();
                    txtPlaca.setText(placaLimpia);
                    if (placaLimpia.length() == 6) {
                        buscarYAutoRellenar(placaLimpia);
                    }
                }
            });
            dialog.show();
        } catch (Exception e) {
            mostrarError("Error al abrir la cámara: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void limpiarFormulario() {
        txtPlaca.clear();
        txtNombre.clear();
        txtCorreo.clear();
        cmbTipoVehiculo.setValue(UsuarioVehiculo.TipoVehiculo.Carro);
        cmbCupo.getSelectionModel().clearSelection();
        cargarCupos();
    }

    private void mostrarError(String mensaje) {
        new Alert(Alert.AlertType.ERROR, mensaje).showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        new Alert(Alert.AlertType.INFORMATION, mensaje).showAndWait();
    }
}
