package com.parqueadero.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML
    private Button btnEntrada;

    @FXML
    private Button btnSalida;

    @FXML
    private Button btnPersonal;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        btnEntrada.setOnAction(e -> abrirPantallaEntrada());
        btnSalida.setOnAction(e -> abrirPantallaSalida());
        btnPersonal.setOnAction(e -> abrirLoginPersonal()); // igual que las otras
    }

    private void abrirPantallaEntrada() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/entrada.fxml"));
            Scene scene = new Scene(loader.load(), 800, 700);
            Stage stage = new Stage();
            stage.setTitle("Registro de Entrada - Parqueadero");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void abrirPantallaSalida() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/salida.fxml"));
            Scene scene = new Scene(loader.load(), 800, 700);
            Stage stage = new Stage();
            stage.setTitle("Registro de Salida - Parqueadero");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void abrirLoginPersonal() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/parqueadero/view/login.fxml"));
            Scene scene = new Scene(loader.load(), 400, 300);
            Stage stage = new Stage();
            stage.setTitle("Acceso Personal - Parqueadero");
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
