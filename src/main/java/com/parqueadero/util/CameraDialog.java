package com.parqueadero.util;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.awt.image.BufferedImage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class CameraDialog extends Stage {
    
    private CameraService cameraService;
    private ImageView imageView;
    private Label statusLabel;
    private Button captureButton;
    private Button cancelButton;
    private Consumer<String> onResult;
    private String scanType; // "QR" o "PLACA"
    private ScheduledExecutorService scanExecutor;
    
    public CameraDialog(String scanType, Consumer<String> onResult) {
        this.scanType = scanType;
        this.onResult = onResult;
        this.cameraService = new CameraService();
        
        initModality(Modality.APPLICATION_MODAL);
        setTitle(scanType.equals("QR") ? "Escanear Código QR" : "Escanear Placa");
        
        createUI();
        
        setOnCloseRequest(e -> {
            stopScanning();
            cameraService.closeCamera();
        });
    }
    
    private void createUI() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        
        // Vista previa de la cámara
        imageView = new ImageView();
        imageView.setFitWidth(640);
        imageView.setFitHeight(480);
        imageView.setPreserveRatio(true);
        imageView.setStyle("-fx-background-color: black;");
        
        // Label de estado
        statusLabel = new Label("Iniciando cámara...");
        statusLabel.setStyle("-fx-font-size: 14px;");
        
        // Botones
        captureButton = new Button("Capturar");
        captureButton.setStyle("-fx-font-size: 14px; -fx-pref-width: 120px;");
        captureButton.setOnAction(e -> captureImage());
        
        cancelButton = new Button("Cancelar");
        cancelButton.setStyle("-fx-font-size: 14px; -fx-pref-width: 120px;");
        cancelButton.setOnAction(e -> close());
        
        HBox buttonBox = new HBox(10, captureButton, cancelButton);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(10));
        
        VBox centerBox = new VBox(10);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.getChildren().addAll(imageView, statusLabel, buttonBox);
        
        root.setCenter(centerBox);
        
        Scene scene = new Scene(root, 700, 600);
        setScene(scene);
        
        // Iniciar la cámara cuando se muestre la ventana
        setOnShown(e -> startCamera());
    }
    
    private void startCamera() {
        Platform.runLater(() -> {
            if (!CameraService.isCameraAvailable()) {
                statusLabel.setText("No se encontró ninguna cámara disponible");
                statusLabel.setStyle("-fx-text-fill: red;");
                captureButton.setDisable(true);
                return;
            }
            
            if (cameraService.initializeCamera()) {
                statusLabel.setText(scanType.equals("QR") 
                    ? "Apunta la cámara al código QR" 
                    : "Apunta la cámara a la placa del vehículo");
                
                cameraService.startCapture(imageView);
                
                // Iniciar escaneo automático
                startAutoScan();
            } else {
                statusLabel.setText("Error al iniciar la cámara");
                statusLabel.setStyle("-fx-text-fill: red;");
                captureButton.setDisable(true);
            }
        });
    }
    
    private void startAutoScan() {
        scanExecutor = Executors.newSingleThreadScheduledExecutor();
        
        scanExecutor.scheduleAtFixedRate(() -> {
            if (!isShowing()) {
                return;
            }
            
            BufferedImage image = cameraService.captureBufferedImage();
            if (image == null) {
                return;
            }
            
            String result = null;
            
            if (scanType.equals("QR")) {
                result = QRScanner.scanQRCode(image);
            } else {
                result = PlateOCR.recognizePlate(image);
            }
            
            final String finalResult = result; // Hacer final para usar en lambda
            
            if (finalResult != null && !finalResult.isEmpty()) {
                Platform.runLater(() -> {
                    statusLabel.setText("¡" + (scanType.equals("QR") ? "Código QR" : "Placa") + " detectado!");
                    statusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    
                    // Esperar un poco antes de cerrar para que el usuario vea el resultado
                    ScheduledExecutorService delayExecutor = Executors.newSingleThreadScheduledExecutor();
                    delayExecutor.schedule(() -> {
                        Platform.runLater(() -> {
                            stopScanning();
                            cameraService.closeCamera();
                            if (onResult != null) {
                                onResult.accept(finalResult);
                            }
                            close();
                        });
                    }, 500, TimeUnit.MILLISECONDS);
                });
            }
        }, 500, 500, TimeUnit.MILLISECONDS); // Escanear cada 500ms
    }
    
    private void captureImage() {
        BufferedImage image = cameraService.captureBufferedImage();
        if (image == null) {
            statusLabel.setText("Error al capturar imagen");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }
        
        statusLabel.setText("Procesando imagen...");
        
        // Procesar en un hilo separado
        Executors.newSingleThreadExecutor().execute(() -> {
            String result = null;
            
            if (scanType.equals("QR")) {
                result = QRScanner.scanQRCodeWithRetry(image, 3);
            } else {
                result = PlateOCR.recognizePlate(image);
            }
            
            final String finalResult = result;
            
            Platform.runLater(() -> {
                if (finalResult != null && !finalResult.isEmpty()) {
                    statusLabel.setText("¡" + (scanType.equals("QR") ? "Código QR" : "Placa") + " detectado: " + finalResult);
                    statusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    
                    // Cerrar después de un momento
                    ScheduledExecutorService delayExecutor = Executors.newSingleThreadScheduledExecutor();
                    delayExecutor.schedule(() -> {
                        Platform.runLater(() -> {
                            stopScanning();
                            cameraService.closeCamera();
                            if (onResult != null) {
                                onResult.accept(finalResult);
                            }
                            close();
                        });
                    }, 1500, TimeUnit.MILLISECONDS);
                } else {
                    statusLabel.setText("No se pudo detectar " + (scanType.equals("QR") ? "el código QR" : "la placa"));
                    statusLabel.setStyle("-fx-text-fill: orange;");
                }
            });
        });
    }
    
    private void stopScanning() {
        if (scanExecutor != null) {
            scanExecutor.shutdown();
            scanExecutor = null;
        }
    }
    
    @Override
    public void close() {
        stopScanning();
        cameraService.closeCamera();
        super.close();
    }
}

