package com.parqueadero.util;

import com.github.sarxos.webcam.Webcam;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class CameraService {
    
    private Webcam webcam;
    private ScheduledExecutorService executor;
    private boolean isCapturing;
    private Runnable onFrameCaptured;
    
    public CameraService() {
        this.isCapturing = false;
    }
    
    /**
     * Inicializa la cámara frontal (o la primera disponible)
     */
    public boolean initializeCamera() {
        try {
            List<Webcam> webcams = Webcam.getWebcams();
            if (webcams.isEmpty()) {
                return false;
            }
            
            // Intentar usar la cámara frontal (última en la lista generalmente)
            // Si no hay frontal, usar la primera disponible
            webcam = webcams.get(webcams.size() - 1);
            
            // Configurar resolución
            Dimension[] sizes = webcam.getViewSizes();
            if (sizes.length > 0) {
                // Usar una resolución media para mejor rendimiento
                Dimension size = sizes[sizes.length - 1];
                webcam.setViewSize(size);
            }
            
            webcam.open();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Inicia la captura de video en el ImageView proporcionado
     */
    public void startCapture(ImageView imageView) {
        if (webcam == null || !webcam.isOpen()) {
            if (!initializeCamera()) {
                throw new RuntimeException("No se pudo inicializar la cámara");
            }
        }
        
        this.isCapturing = true;
        
        executor = Executors.newSingleThreadScheduledExecutor();
        
        executor.scheduleAtFixedRate(() -> {
            if (isCapturing && webcam.isOpen()) {
                try {
                    BufferedImage bufferedImage = webcam.getImage();
                    if (bufferedImage != null) {
                        Image fxImage = SwingFXUtils.toFXImage(bufferedImage, null);
                        Platform.runLater(() -> {
                            if (imageView != null) {
                                imageView.setImage(fxImage);
                            }
                            if (onFrameCaptured != null) {
                                onFrameCaptured.run();
                            }
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, 0, 33, TimeUnit.MILLISECONDS); // ~30 FPS
    }
    
    /**
     * Captura una imagen actual de la cámara
     */
    public Image captureImage() {
        if (webcam == null || !webcam.isOpen()) {
            return null;
        }
        
        try {
            BufferedImage bufferedImage = webcam.getImage();
            if (bufferedImage != null) {
                return SwingFXUtils.toFXImage(bufferedImage, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    /**
     * Captura un BufferedImage para procesamiento
     */
    public BufferedImage captureBufferedImage() {
        if (webcam == null || !webcam.isOpen()) {
            return null;
        }
        
        try {
            return webcam.getImage();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Detiene la captura de video
     */
    public void stopCapture() {
        isCapturing = false;
        if (executor != null) {
            executor.shutdown();
            executor = null;
        }
    }
    
    /**
     * Cierra la cámara
     */
    public void closeCamera() {
        stopCapture();
        if (webcam != null && webcam.isOpen()) {
            webcam.close();
        }
    }
    
    /**
     * Establece un callback para cuando se capture un frame
     */
    public void setOnFrameCaptured(Runnable callback) {
        this.onFrameCaptured = callback;
    }
    
    /**
     * Verifica si la cámara está disponible
     */
    public static boolean isCameraAvailable() {
        try {
            List<Webcam> webcams = Webcam.getWebcams();
            return !webcams.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Obtiene el número de cámaras disponibles
     */
    public static int getAvailableCamerasCount() {
        try {
            return Webcam.getWebcams().size();
        } catch (Exception e) {
            return 0;
        }
    }
}

