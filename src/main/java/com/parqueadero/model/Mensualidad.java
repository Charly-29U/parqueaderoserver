package com.parqueadero.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Mensualidad {
    private int id;
    private int usuarioId;
    private Integer cupoId; // Cambiado a Integer para permitir null
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private boolean activo;
    private double valorPagado;
    private LocalDateTime fechaPago;
    private Integer turnoId;
    private Integer parqueaderoId; // Sucursal a la que pertenece la mensualidad

    public Mensualidad() {
    }

    public Mensualidad(int usuarioId, int cupoId, LocalDate fechaInicio, LocalDate fechaFin, boolean activo) {
        this.usuarioId = usuarioId;
        this.cupoId = cupoId;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.activo = activo;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getCupoId() {
        return cupoId;
    }

    public void setCupoId(Integer cupoId) {
        this.cupoId = cupoId;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean estaActivaHoy() {
        LocalDate hoy = LocalDate.now();
        return activo &&
                (fechaInicio == null || !hoy.isBefore(fechaInicio)) &&
                (fechaFin == null || !hoy.isAfter(fechaFin));
    }

    public double getValorPagado() {
        return valorPagado;
    }

    public void setValorPagado(double valorPagado) {
        this.valorPagado = valorPagado;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
    }

    public Integer getTurnoId() {
        return turnoId;
    }

    public void setTurnoId(Integer turnoId) {
        this.turnoId = turnoId;
    }

    public Integer getParqueaderoId() {
        return parqueaderoId;
    }

    public void setParqueaderoId(Integer parqueaderoId) {
        this.parqueaderoId = parqueaderoId;
    }

}