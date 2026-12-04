package com.parqueadero.util;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class QRScanner {
    
    /**
     * Escanea un código QR desde una imagen BufferedImage
     */
    public static String scanQRCode(BufferedImage image) {
        if (image == null) {
            return null;
        }
        
        try {
            LuminanceSource source = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            
            Map<DecodeHintType, Object> hints = new HashMap<>();
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
            hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
            
            MultiFormatReader reader = new MultiFormatReader();
            Result result = reader.decode(bitmap, hints);
            
            return result.getText();
        } catch (NotFoundException e) {
            // No se encontró código QR en la imagen
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Intenta escanear un código QR múltiples veces desde una imagen
     * Útil cuando la imagen puede tener movimiento
     */
    public static String scanQRCodeWithRetry(BufferedImage image, int maxRetries) {
        String result = null;
        int attempts = 0;
        
        while (result == null && attempts < maxRetries) {
            result = scanQRCode(image);
            attempts++;
            
            if (result == null && attempts < maxRetries) {
                try {
                    Thread.sleep(100); // Esperar un poco antes de reintentar
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        return result;
    }
}

