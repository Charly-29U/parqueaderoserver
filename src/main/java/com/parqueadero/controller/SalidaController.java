package com.parqueadero.controller;
import java.io.IOException;
import java.util.Optional;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Ticket;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.CupoService;
import com.parqueadero.service.TurnoService;
import com.parqueadero.model.Empleado;
import com.parqueadero.service.TicketService;
import com.parqueadero.service.FacturaElectronicaService;
import com.parqueadero.service.CorreoService;
import com.parqueadero.dao.UsuarioVehiculoDAO;
import com.parqueadero.model.UsuarioVehiculo;
import com.lowagie.text.DocumentException;
import jakarta.mail.MessagingException;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

// ==== IMPORTS PARA QR ====
import com.github.sarxos.webcam.Webcam;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.ImageView;

import java.awt.image.BufferedImage;

public class SalidaController implements Initializable {

    @FXML private TextField txtBuscar;
    @FXML private Button btnBuscar;
    @FXML private Button btnRegistrarSalida;
    @FXML private Button btnEscanearQR;      // 👈 NUEVO BOTÓN
    @FXML private TextField txtValorPagado;
    @FXML private Label lblPlaca;
    @FXML private Label lblFechaEntrada;
    @FXML private Label lblTiempoEstacionado;
    @FXML private Label lblMontoCalculado;
    @FXML private Label lblCambio;
    @FXML private Label lblCupo;
    @FXML private VBox vboxInfo;
    @FXML private Button btnFacturaElectronica;

    private TicketService ticketService;
    private CupoService cupoService;
    private TurnoService turnoService;
    private AutenticacionService autenticacionService;
    private FacturaElectronicaService facturaService;
    private CorreoService correoService;
    private UsuarioVehiculoDAO usuarioDAO;
    private Ticket ticketActual;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ticketService = TicketService.getInstancia();
        cupoService = CupoService.getInstancia();
        autenticacionService = AutenticacionService.getInstancia();
        turnoService = TurnoService.getInstancia();
        facturaService = new FacturaElectronicaService();
        correoService = new CorreoService("servercms0@gmail.com", "gxzh znmt csil pszr");
        usuarioDAO = new UsuarioVehiculoDAO();

        // Botones que ya tenías
        btnBuscar.setOnAction(e -> buscarTicket());
        btnRegistrarSalida.setOnAction(e -> registrarSalida());
        btnRegistrarSalida.setDisable(true);

        // Botón de factura electrónica
        if (btnFacturaElectronica != null) {
            btnFacturaElectronica.setOnAction(e -> generarYEnviarFacturaElectronica());
            btnFacturaElectronica.setDisable(true);
        }

        // Actualizar cambio automáticamente al escribir
        if (txtValorPagado != null) {
            txtValorPagado.textProperty().addListener((obs, oldValue, newValue) -> actualizarCambio());
        }

        // 👇 NUEVA ACCIÓN: ESCANEAR QR
        if (btnEscanearQR != null) {
            btnEscanearQR.setOnAction(e -> escanearQR());
        }
    }

    // ==========================
    //     LECTOR DE CÓDIGO QR
    // ==========================
    /**
     * 📷 Abre una ventana con la webcam, escanea un QR y llena txtBuscar
     * con el código del ticket (o el texto crudo del QR si no es JSON).
     */
    private void escanearQR() {
        Stage stage = new Stage();
        StackPane root = new StackPane();
        ImageView imageView = new ImageView();
        root.getChildren().add(imageView);

        Scene scene = new Scene(root, 640, 480);
        stage.setTitle("Escanear código QR");
        stage.setScene(scene);
        stage.show();

        new Thread(() -> {
            Webcam webcam = null;
            try {
                // Validar turno abierto
                Empleado empleado = autenticacionService.getEmpleadoActual();
                turnoService.obtenerTurnoIdActualObligatorio(empleado);
                webcam = Webcam.getDefault();
                if (webcam == null) {
                    Platform.runLater(() -> {
                        mostrarError("No se encontró ninguna cámara web.");
                        stage.close();
                    });
                    return;
                }

                webcam.setViewSize(new java.awt.Dimension(640, 480));
                webcam.open();

                boolean detected = false;

                while (!detected && stage.isShowing()) {
                    BufferedImage image = webcam.getImage();
                    if (image == null) {
                        Thread.sleep(100);
                        continue;
                    }

                    // Mostrar vista previa
                    BufferedImage finalImage = image;
                    Platform.runLater(() ->
                            imageView.setImage(SwingFXUtils.toFXImage(finalImage, null))
                    );

                    try {
                        // Validar turno abierto

                        turnoService.obtenerTurnoIdActualObligatorio(empleado);
                        LuminanceSource source = new BufferedImageLuminanceSource(image);
                        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
                        Result result = new MultiFormatReader().decode(bitmap);

                        if (result != null) {
                            detected = true;
                            String qrData = result.getText().trim();
                            String codigoExtraido = extraerCodigoDelQR(qrData);

                            Platform.runLater(() -> {
                                // Si extrajo codigoTicket del JSON, usa eso.
                                // Si no, coloca el texto completo del QR.
                                String texto = codigoExtraido.isEmpty() ? qrData : codigoExtraido;
                                txtBuscar.setText(texto);
                                stage.close();
                            });
                        }
                    } catch (NotFoundException e) {
                        // No se detectó QR en este frame, continuar
                    }

                    Thread.sleep(100);
                }
            } catch (Exception e) {
                String msg = (e.getMessage() != null) ? e.getMessage() : e.toString();
                Platform.runLater(() -> mostrarError("Error al usar la cámara: " + msg));
            } finally {
                if (webcam != null && webcam.isOpen()) {
                    webcam.close();
                }
            }
        }).start();

        // Si el usuario cierra la ventana manualmente, aseguramos que se cierre la cámara
        stage.setOnCloseRequest(event -> {
            // El hilo se encargará de cerrar la cámara en el finally
        });
    }

    /**
     * 🧠 Intenta extraer el campo "codigoTicket" de un JSON dentro del QR.
     * Si no puede, devuelve "" para indicar que se use el texto completo.
     */
    private String extraerCodigoDelQR(String qrData) {
        if (qrData == null || qrData.isEmpty()) {
            return "";
        }

        String codigo = qrData.trim();

        // Si contiene el campo "codigoTicket", intentar extraerlo a mano
        if (codigo.contains("\"codigoTicket\"")) {
            try {
                // Validar turno abierto
                Empleado empleado = autenticacionService.getEmpleadoActual();
                turnoService.obtenerTurnoIdActualObligatorio(empleado);
                String patron = "\"codigoTicket\":\"";
                int inicio = codigo.indexOf(patron);
                if (inicio >= 0) {
                    inicio += patron.length();
                    int fin = codigo.indexOf("\"", inicio);
                    if (fin > inicio) {
                        return codigo.substring(inicio, fin);
                    }
                }
            } catch (Exception ignored) {}
        }

        // Si no es JSON, pero parece un código "simple" (sin llaves, ni muy largo),
        // se puede usar el texto completo como código.
        if (!codigo.contains("{") && !codigo.contains("}") && codigo.length() <= 20) {
            return codigo;
        }

        // No se pudo decidir -> que el llamador use el texto crudo si quiere.
        return "";
    }

    // ==========================
    //         BÚSQUEDA
    // ==========================
    @FXML
    private void buscarTicket() {
        String busqueda = txtBuscar.getText().trim();

        if (busqueda.isEmpty()) {
            mostrarError("Por favor ingrese un código de ticket o placa");
            return;
        }

        try {
            // Validar turno abierto
            Empleado empleado = autenticacionService.getEmpleadoActual();
            turnoService.obtenerTurnoIdActualObligatorio(empleado);
            // Buscar primero por código
            ticketActual = ticketService.buscarTicketPorCodigo(busqueda);

            // Si no se encuentra, buscar por placa
            if (ticketActual == null) {
                ticketActual = ticketService.buscarTicketPorPlaca(busqueda);
            }

            if (ticketActual != null) {
                mostrarInformacionTicket();
                btnRegistrarSalida.setDisable(false);
                // Habilitar botón de factura electrónica solo si el ticket está cerrado
                if (btnFacturaElectronica != null) {
                    btnFacturaElectronica.setDisable(!ticketActual.isCerrado());
                }
            } else {
                mostrarError("No se encontró un ticket abierto con ese código o placa");
                limpiarInformacion();
            }
        } catch (Exception e) {
            mostrarError("Error al buscar ticket: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void mostrarInformacionTicket() {
        if (ticketActual == null) {
            return;
        }

        lblPlaca.setText("Placa: " + ticketActual.getPlaca());
        lblFechaEntrada.setText("Fecha Entrada: " +
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));

        long minutos = ticketActual.getMinutosEstacionado();
        long horas = minutos / 60;
        long minutosRestantes = minutos % 60;
        lblTiempoEstacionado.setText(String.format("Tiempo: %d horas y %d minutos", horas, minutosRestantes));

        double monto = ticketService.calcularMontoTicket(ticketActual);
        ticketActual.setMontoPagar(monto);
        lblMontoCalculado.setText(String.format("Monto a pagar: $%.2f", monto));
        txtValorPagado.setText(String.format("%.2f", monto));

        if (ticketActual.getCupoId() != null) {
            Cupo cupo = cupoService.obtenerPorId(ticketActual.getCupoId());
            if (cupo != null) {
                lblCupo.setText("Cupo: " + cupo.getCodigo());
            } else {
                lblCupo.setText("Cupo: N/A");
            }
        } else {
            lblCupo.setText("Cupo: Sin asignar");
        }

        vboxInfo.setVisible(true);
    }

    @FXML
    private void anularTicket() {
        if (ticketActual == null) {
            mostrarError("Primero busca un ticket.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Anular Ticket");
        dialog.setHeaderText("Ingrese el motivo de anulación:");
        dialog.setContentText("Motivo:");

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().trim().isEmpty()) {
            mostrarError("Debe ingresar un motivo.");
            return;
        }

        String motivo = result.get().trim();

        boolean ok = ticketService.anularTicket(ticketActual.getId(), motivo);

        if (ok) {
            mostrarInfo("El ticket fue ANULADO correctamente.");
            limpiarFormulario();   // 👈 usa tu método existente
        } else {
            mostrarError("No se pudo anular el ticket.");
        }
    }


    /**
     * Calcula y muestra el cambio (o cuánto falta) en el label lblCambio
     * a partir del monto a pagar del ticket y el valor escrito en txtValorPagado.
     */
    private void actualizarCambio() {
        if (lblCambio == null || txtValorPagado == null) {
            return;
        }

        if (ticketActual == null) {
            lblCambio.setText("");
            return;
        }

        String texto = txtValorPagado.getText();
        if (texto == null) {
            lblCambio.setText("");
            return;
        }

        texto = texto.trim().replace(",", ".");
        if (texto.isEmpty()) {
            lblCambio.setText("");
            return;
        }

        double monto = ticketActual.getMontoPagar();
        try {
            // Validar turno abierto
            Empleado empleado = autenticacionService.getEmpleadoActual();
            turnoService.obtenerTurnoIdActualObligatorio(empleado);
            double pagado = Double.parseDouble(texto);
            double diferencia = pagado - monto;

            if (diferencia < 0) {
                lblCambio.setText(String.format("Faltan $%.2f", Math.abs(diferencia)));
            } else {
                lblCambio.setText(String.format("Cambio: $%.2f", diferencia));
            }
        } catch (NumberFormatException e) {
            lblCambio.setText("Valor inválido");
        }
    }

    // ==========================
    //      REGISTRAR SALIDA
    // ==========================
    @FXML
    private void registrarSalida() {
        if (ticketActual == null) {
            mostrarError("No hay ticket seleccionado");
            return;
        }

        try {
            // Validar turno abierto
            Empleado empleado = autenticacionService.getEmpleadoActual();
            turnoService.obtenerTurnoIdActualObligatorio(empleado);
            String textoValor = txtValorPagado.getText() != null
                    ? txtValorPagado.getText().trim().replace(",", ".")
                    : "";
            if (textoValor.isEmpty()) {
                mostrarError("Ingrese el valor que paga el cliente.");
                return;
            }

            double valorPagado = Double.parseDouble(textoValor);

            if (valorPagado < 0) {
                mostrarError("El valor pagado no puede ser negativo");
                return;
            }

            double monto = ticketActual.getMontoPagar();
            if (valorPagado < monto) {
                double faltante = monto - valorPagado;
                mostrarError(String.format("El valor pagado es menor al monto a pagar (faltan $%.2f).", faltante));
                return;
            }

            // Actualizamos el label de cambio por si aún no se ha actualizado
            actualizarCambio();

            ticketActual = ticketService.cerrarTicket(ticketActual.getId(), valorPagado);

            // Habilitar botón de factura electrónica después de cerrar el ticket
            if (btnFacturaElectronica != null) {
                btnFacturaElectronica.setDisable(false);
            }

            mostrarComprobante();
            limpiarFormulario();

        } catch (NumberFormatException e) {
            mostrarError("Por favor ingrese un valor válido");
        } catch (Exception e) {
            mostrarError("Error al registrar salida: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==========================
    //        COMPROBANTE
    // ==========================
    private void mostrarComprobante() {
        if (ticketActual == null) {
            return;
        }

        // 👉 Nuevos cálculos
        double montoAPagar = ticketActual.getMontoPagar();      // total calculado por el sistema
        double valorPagado = ticketActual.getValorPagado();     // lo que escribió el operario
        double cambio = valorPagado - montoAPagar;              // cambio devuelto

        StringBuilder comprobante = new StringBuilder();
        comprobante.append("================================\n");
        comprobante.append("       COMPROBANTE DE SALIDA    \n");
        comprobante.append("================================\n\n");
        comprobante.append("Código Ticket: ").append(ticketActual.getCodigoTicket()).append("\n");
        comprobante.append("Placa: ").append(ticketActual.getPlaca()).append("\n");
        comprobante.append("Fecha Entrada: ").append(
                ticketActual.getFechaEntrada().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n");
        comprobante.append("Fecha Salida: ").append(
                ticketActual.getFechaSalida().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ).append("\n");
        Empleado empleado1 = autenticacionService.getEmpleadoActual();
        comprobante.append("Parqueadero: ").append(empleado1.getParqueadero()).append("\n");

        long minutos = ticketActual.getMinutosEstacionado();
        long horas = minutos / 60;
        long minutosRestantes = minutos % 60;
        comprobante.append("Tiempo: ").append(horas).append("h ").append(minutosRestantes).append("m\n\n");

        comprobante.append("----------- DETALLE DEL PAGO -----------\n");
        comprobante.append("Monto a Pagar : $").append(String.format("%.2f", montoAPagar)).append("\n");
        comprobante.append("Valor Pagado  : $").append(String.format("%.2f", valorPagado)).append("\n");
        comprobante.append("Cambio        : $").append(String.format("%.2f", cambio)).append("\n");
        comprobante.append("----------------------------------------\n\n");

        comprobante.append("================================\n");
        comprobante.append("     ¡Gracias por su visita!    \n");
        comprobante.append("================================\n");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Salida Registrada");
        alert.setHeaderText("Comprobante de Salida");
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

    private void imprimirComprobante(String contenido) {
        try {
            // Validar turno abierto
            Empleado empleado = autenticacionService.getEmpleadoActual();
            turnoService.obtenerTurnoIdActualObligatorio(empleado);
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

    // ==========================
    //   FACTURA ELECTRÓNICA
    // ==========================
    @FXML
    private void generarYEnviarFacturaElectronica() {
        if (ticketActual == null || !ticketActual.isCerrado()) {
            mostrarError("El ticket debe estar cerrado para generar la factura electrónica.");
            return;
        }

        try {
            Empleado empleado = autenticacionService.getEmpleadoActual();
            Cupo cupo = null;
            if (ticketActual.getCupoId() != null) {
                cupo = cupoService.obtenerPorId(ticketActual.getCupoId());
            }

            // Obtener usuario para el correo
            UsuarioVehiculo usuario = null;
            if (ticketActual.getUsuarioId() != null) {
                usuario = usuarioDAO.obtenerPorId(ticketActual.getUsuarioId());
            } else if (ticketActual.getPlaca() != null) {
                usuario = usuarioDAO.obtenerPorPlaca(ticketActual.getPlaca());
            }

            String correoDestino = (usuario != null && usuario.getCorreo() != null && !usuario.getCorreo().isBlank())
                    ? usuario.getCorreo()
                    : null;

            if (correoDestino == null) {
                mostrarError("No se encontró un correo electrónico asociado a este ticket. No se puede enviar la factura.");
                return;
            }

            // Generar PDF de factura
            java.io.File facturaPDF = facturaService.generarFacturaSalida(ticketActual, empleado, cupo);

            // Crear copias finales para usar en la lambda
            final String correoFinal = correoDestino;
            final java.io.File facturaFinal = facturaPDF;
            final Empleado empleadoFinal = empleado;
            final Ticket ticketFinal = ticketActual;

            // Enviar por correo en segundo plano
            new Thread(() -> {
                try {
                    String asunto = "Factura Electrónica - Salida de Parqueadero";
                    String html = """
                            <h2>Factura Electrónica de Salida</h2>
                            <p>Estimado cliente,</p>
                            <p>Adjuntamos su factura electrónica correspondiente a la salida del vehículo con placa <b>%s</b>.</p>
                            <p>Por favor conserve este documento como comprobante.</p>
                            <br>
                            <p>Atentamente,<br>Parqueadero %s</p>
                            """.formatted(ticketFinal.getPlaca(), empleadoFinal.getParqueadero());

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

    // ==========================
    //      UTILIDADES UI
    // ==========================
    private void limpiarFormulario() {
        txtBuscar.clear();
        txtValorPagado.clear();
        limpiarInformacion();
        btnRegistrarSalida.setDisable(true);
        if (btnFacturaElectronica != null) {
            btnFacturaElectronica.setDisable(true);
        }
        ticketActual = null;
    }

    private void limpiarInformacion() {
        lblPlaca.setText("");
        lblFechaEntrada.setText("");
        lblTiempoEstacionado.setText("");
        lblMontoCalculado.setText("");
        if (lblCambio != null) {
            lblCambio.setText("");
        }
        lblCupo.setText("");
        vboxInfo.setVisible(false);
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
