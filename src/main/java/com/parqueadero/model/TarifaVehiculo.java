package com.parqueadero.model;

public class TarifaVehiculo {
    private int id;
    private String tipoVehiculo; // Carro, Moto, Bicicleta
    private double factor;       // multiplicador sobre la tarifa base
    private Double precioMensual; // puede ser null

    public TarifaVehiculo() {
    }

    public TarifaVehiculo(String tipoVehiculo, double factor, Double precioMensual) {
        this.tipoVehiculo = tipoVehiculo;
        this.factor = factor;
        this.precioMensual = precioMensual;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTipoVehiculo() {
        return tipoVehiculo;
    }

    public void setTipoVehiculo(String tipoVehiculo) {
        this.tipoVehiculo = tipoVehiculo;
    }

    public double getFactor() {
        return factor;
    }

    public void setFactor(double factor) {
        this.factor = factor;
    }

    public Double getPrecioMensual() {
        return precioMensual;
    }

    public void setPrecioMensual(Double precioMensual) {
        this.precioMensual = precioMensual;
    }
}