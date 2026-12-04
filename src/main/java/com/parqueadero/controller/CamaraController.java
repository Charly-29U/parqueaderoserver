package com.parqueadero.controller;

import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamResolution;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.awt.*;
import java.awt.image.BufferedImage;

public class CamaraController {

    @FXML
    private ImageView cameraView;
    @FXML
    private TextField plateField;

    private Webcam webcam;
    private volatile boolean running;

    @FXML
    public void initialize() {
        webcam = Webcam.getDefault();

        // ✅ Usa una resolución soportada (por ejemplo 640x480)
        Dimension size = new Dimension(640, 480);
        webcam.setViewSize(size);

        webcam.open();

        running = true;
        Thread camThread = new Thread(() -> {
            while (running) {
                BufferedImage image = webcam.getImage();
                if (image != null) {
                    Image fxImage = SwingFXUtils.toFXImage(image, null);
                    Platform.runLater(() -> cameraView.setImage(fxImage));
                }
                try {
                    Thread.sleep(33); // ~30 FPS
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        camThread.setDaemon(true);
        camThread.start();
    }

    @FXML
    private void onScanPlate() {
        if (webcam == null || !webcam.isOpen()) {
            System.err.println("⚠️ La cámara no está activa.");
            return;
        }

        BufferedImage snapshot = webcam.getImage();

        ITesseract tesseract = new Tesseract();

        // ⚙️ Ruta al directorio tessdata
        tesseract.setDatapath("C:\\Program Files\\Tesseract-OCR\\tessdata");

        // Solo reconocer letras y números
        tesseract.setLanguage("eng");
        tesseract.setTessVariable("tessedit_char_whitelist", "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789");

        new Thread(() -> {
            try {
                // 🔍 OCR
                String result = tesseract.doOCR(snapshot);

                // Limpieza básica del texto detectado
                result = result.replaceAll("[^A-Z0-9]", "").trim();

                // ✅ Usa una variable final para pasarla al runLater
                final String finalResult = result;

                Platform.runLater(() -> plateField.setText(finalResult));
                System.out.println("📖 Placa detectada: " + finalResult);

            } catch (TesseractException e) {
                e.printStackTrace();
            }
        }).start();
    }

    public void stopCamera() {
        running = false;
        if (webcam != null) {
            webcam.close();
        }
    }
}