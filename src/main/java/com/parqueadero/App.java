package com.parqueadero;

import com.parqueadero.service.MensualidadService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {
    
    @Override
    public void start(Stage stage) throws IOException {
        // Verificar y desactivar mensualidades vencidas al iniciar la aplicación
        try {
            MensualidadService mensualidadService = MensualidadService.getInstancia();
            int mensualidadesDesactivadas = mensualidadService.verificarYDesactivarVencidas();
            if (mensualidadesDesactivadas > 0) {
                System.out.println("Se desactivaron " + mensualidadesDesactivadas + " mensualidad(es) vencida(s) al iniciar la aplicación.");
            }
        } catch (Exception e) {
            System.err.println("Error al verificar mensualidades vencidas al iniciar: " + e.getMessage());
            e.printStackTrace();
        }
        
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("/com/parqueadero/view/login.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 500, 400);
        stage.setTitle("Sistema de Parqueadero - Login");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }
    
    public static void main(String[] args) {
        launch();
    }
}