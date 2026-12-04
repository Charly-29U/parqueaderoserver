package com.parqueadero.util;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import java.awt.image.BufferedImage;

public class PlateOCR {
    
    private static Tesseract tesseract;
    
    static {
        try {
            tesseract = new Tesseract();
            // Configurar el idioma (español + inglés para placas)
            tesseract.setLanguage("eng");
            // Configurar modo de página para mejorar reconocimiento de placas
            tesseract.setPageSegMode(7); // PSM_SINGLE_LINE
            tesseract.setTessVariable("tessedit_char_whitelist", "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Reconoce el texto de una placa desde una imagen
     */
    public static String recognizePlate(BufferedImage image) {
        if (image == null || tesseract == null) {
            return null;
        }
        
        try {
            // Preprocesar la imagen para mejorar el reconocimiento
            BufferedImage processedImage = preprocessImage(image);
            
            String result = tesseract.doOCR(processedImage);
            
            // Limpiar y formatear el resultado
            if (result != null) {
                result = result.trim();
                result = result.replaceAll("\\s+", "");
                result = result.toUpperCase();
                
                // Formatear como placa colombiana (ABC-123)
                if (result.length() >= 6) {
                    String letras = result.substring(0, Math.min(3, result.length()));
                    String numeros = result.substring(3);
                    
                    // Filtrar solo letras y números
                    letras = letras.replaceAll("[^A-Z]", "");
                    numeros = numeros.replaceAll("[^0-9]", "");
                    
                    if (letras.length() >= 3 && numeros.length() >= 3) {
                        return letras.substring(0, 3) + "-" + numeros.substring(0, 3);
                    }
                }
            }
            
            return result;
        } catch (TesseractException e) {
            e.printStackTrace();
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Preprocesa la imagen para mejorar el reconocimiento OCR
     */
    private static BufferedImage preprocessImage(BufferedImage image) {
        // Convertir a escala de grises
        BufferedImage gray = new BufferedImage(
            image.getWidth(),
            image.getHeight(),
            BufferedImage.TYPE_BYTE_GRAY
        );
        
        java.awt.Graphics2D g = gray.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        
        // Aplicar contraste y brillo básicos
        // (Esto es una implementación simple, se puede mejorar con filtros más avanzados)
        
        return gray;
    }
    
    /**
     * Verifica si Tesseract está disponible
     */
    public static boolean isAvailable() {
        return tesseract != null;
    }
}

