package com.parqueadero.model;

public class Tarifa {
    private int id;
    private int minutos;
    private double precio;

    public Tarifa() {
    }

    public Tarifa(int id, int minutos, double precio) {
        this.id = id;
        this.minutos = minutos;
        this.precio = precio;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getMinutos() {
        return minutos;
    }

    public void setMinutos(int minutos) {
        this.minutos = minutos;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    @Override
    public String toString() {
        return minutos + " minutos = $" + precio;
    }
}

