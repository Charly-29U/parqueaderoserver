package com.parqueadero.model;

import java.time.LocalDateTime;

public class Vehiculo {
    private String placa;
    private String nombrePropietario;
    private LocalDateTime fechaEntrada;
    private int lugar;
    private String codigoTicket;
    
    public Vehiculo() {
    }
    
    public Vehiculo(String placa, String nombrePropietario, int lugar, String codigoTicket) {
        this.placa = placa;
        this.nombrePropietario = nombrePropietario;
        this.fechaEntrada = LocalDateTime.now();
        this.lugar = lugar;
        this.codigoTicket = codigoTicket;
    }
    
    public String getPlaca() {
        return placa;
    }
    
    public void setPlaca(String placa) {
        this.placa = placa;
    }
    
    public String getNombrePropietario() {
        return nombrePropietario;
    }
    
    public void setNombrePropietario(String nombrePropietario) {
        this.nombrePropietario = nombrePropietario;
    }
    
    public LocalDateTime getFechaEntrada() {
        return fechaEntrada;
    }
    
    public void setFechaEntrada(LocalDateTime fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }
    
    public int getLugar() {
        return lugar;
    }
    
    public void setLugar(int lugar) {
        this.lugar = lugar;
    }
    
    public String getCodigoTicket() {
        return codigoTicket;
    }
    
    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
    }
    
    public long getHorasEstacionado() {
        if (fechaEntrada == null) {
            return 0;
        }
        return java.time.Duration.between(fechaEntrada, LocalDateTime.now()).toHours();
    }
    
    public long getMinutosEstacionado() {
        if (fechaEntrada == null) {
            return 0;
        }
        return java.time.Duration.between(fechaEntrada, LocalDateTime.now()).toMinutes();
    }
}



