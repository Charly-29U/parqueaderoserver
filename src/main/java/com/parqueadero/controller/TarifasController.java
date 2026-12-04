package com.parqueadero.controller;

import com.parqueadero.model.Tarifa;
import com.parqueadero.model.TarifaVehiculo;
import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.service.TarifaService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

public class TarifasController implements Initializable {
    
    @FXML private TextField txtMinutos;
    @FXML private TextField txtPrecio;
    @FXML private TextField txtFactorCarro;
    @FXML private TextField txtFactorMoto;
    @FXML private TextField txtFactorBicicleta;
    @FXML private TextField txtMensualCarro;
    @FXML private TextField txtMensualMoto;
    @FXML private TextField txtMensualBicicleta;
    @FXML private Label lblMinutosGracia;
    @FXML private Label lblTarifaActual;
    
    private TarifaService tarifaService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        tarifaService = TarifaService.getInstancia();
        cargarTarifaActual();
        cargarTarifasVehiculo();
        lblMinutosGracia.setText("Minutos de gracia: " + tarifaService.getMinutosGracia());
    }
    
    private void cargarTarifaActual() {
        Tarifa tarifa = tarifaService.obtenerTarifaActual();
        if (tarifa != null) {
            txtMinutos.setText(String.valueOf(tarifa.getMinutos()));
            txtPrecio.setText(String.valueOf(tarifa.getPrecio()));
            lblTarifaActual.setText("Tarifa actual: " + tarifa.getMinutos() + 
                                   " minutos = $" + tarifa.getPrecio());
        } else {
            lblTarifaActual.setText("No hay tarifa configurada");
        }
    }
    
    private void cargarTarifasVehiculo() {
        cargarTarifaVehiculoEnCampos(UsuarioVehiculo.TipoVehiculo.Carro, txtFactorCarro, txtMensualCarro);
        cargarTarifaVehiculoEnCampos(UsuarioVehiculo.TipoVehiculo.Moto, txtFactorMoto, txtMensualMoto);
        cargarTarifaVehiculoEnCampos(UsuarioVehiculo.TipoVehiculo.Bicicleta, txtFactorBicicleta, txtMensualBicicleta);
    }

    private void cargarTarifaVehiculoEnCampos(UsuarioVehiculo.TipoVehiculo tipo, TextField txtFactor, TextField txtMensual) {
        TarifaVehiculo tv = tarifaService.obtenerTarifaVehiculo(tipo);
        if (tv != null) {
            txtFactor.setText(String.valueOf(tv.getFactor()));
            if (tv.getPrecioMensual() != null) {
                txtMensual.setText(String.valueOf(tv.getPrecioMensual()));
            } else {
                txtMensual.clear();
            }
        }
    }
    
    @FXML
    private void guardarTarifa() {
        try {
            int minutos = Integer.parseInt(txtMinutos.getText().trim());
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            
            if (minutos <= 0 || precio < 0) {
                mostrarError("Los valores deben ser positivos");
                return;
            }
            
            Tarifa tarifa = tarifaService.obtenerTarifaActual();
            if (tarifa == null) {
                mostrarError("No se encontró una tarifa para actualizar");
                return;
            }
            
            tarifa.setMinutos(minutos);
            tarifa.setPrecio(precio);
            
            // Obtener datos anteriores para auditoría
            String datosAnteriores = String.format("Minutos: %d, Precio: $%.2f", 
                tarifa.getMinutos(), tarifa.getPrecio());
            
            if (tarifaService.actualizarTarifa(tarifa)) {
                // Guardar tarifas por tipo de vehículo
                guardarTarifaVehiculoDesdeCampos(UsuarioVehiculo.TipoVehiculo.Carro, txtFactorCarro, txtMensualCarro);
                guardarTarifaVehiculoDesdeCampos(UsuarioVehiculo.TipoVehiculo.Moto, txtFactorMoto, txtMensualMoto);
                guardarTarifaVehiculoDesdeCampos(UsuarioVehiculo.TipoVehiculo.Bicicleta, txtFactorBicicleta, txtMensualBicicleta);

                // Registrar auditoría
                String datosNuevos = String.format("Minutos: %d, Precio: $%.2f", minutos, precio);
                com.parqueadero.service.AuditoriaService.getInstancia().registrarTarifa(
                    "MODIFICAR", 
                    String.format("Tarifa actualizada - %d minutos = $%.2f", minutos, precio),
                    tarifa.getId(), datosAnteriores, datosNuevos);

                mostrarInfo("Tarifas actualizadas exitosamente");
                cargarTarifaActual();
                cargarTarifasVehiculo();
            } else {
                mostrarError("Error al actualizar la tarifa");
            }
        } catch (NumberFormatException e) {
            mostrarError("Por favor ingrese valores numéricos válidos");
        }
    }
    
    private void guardarTarifaVehiculoDesdeCampos(UsuarioVehiculo.TipoVehiculo tipo, TextField txtFactor, TextField txtMensual) {
        try {
            String factorStr = txtFactor.getText().trim();
            if (factorStr.isEmpty()) {
                return; // no modificar
            }
            double factor = Double.parseDouble(factorStr);
            if (factor <= 0) {
                return;
            }
            String mensualStr = txtMensual.getText() != null ? txtMensual.getText().trim() : "";
            Double mensual = null;
            if (!mensualStr.isEmpty()) {
                mensual = Double.parseDouble(mensualStr);
            }
            TarifaVehiculo tv = new TarifaVehiculo(tipo.name(), factor, mensual);
            tarifaService.guardarTarifaVehiculo(tv);
        } catch (NumberFormatException e) {
            // Ignorar errores individuales, ya que el mensaje general ya se maneja arriba
        }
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

