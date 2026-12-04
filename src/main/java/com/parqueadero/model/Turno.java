package com.parqueadero.model;

import java.time.LocalDateTime;

public class Turno {
    private int id;
    private int empleadoId;
    private int cajaId;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaCierre;
    private double montoInicial;
    private Double montoFinal;
    /**
     * Abierto, Pendiente Cierre, Cerrado Aprobado, Cerrado Rechazado
     */
    private String estado;

    private Empleado empleado;
    private Caja caja;

    public Turno() {}

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(int empleadoId) {
        this.empleadoId = empleadoId;
    }

    public int getCajaId() {
        return cajaId;
    }

    public void setCajaId(int cajaId) {
        this.cajaId = cajaId;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public double getMontoInicial() {
        return montoInicial;
    }

    public void setMontoInicial(double montoInicial) {
        this.montoInicial = montoInicial;
    }

    public Double getMontoFinal() {
        return montoFinal;
    }

    public void setMontoFinal(Double montoFinal) {
        this.montoFinal = montoFinal;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public void setEmpleado(Empleado empleado) {
        this.empleado = empleado;
    }

    public Caja getCaja() {
        return caja;
    }

    public void setCaja(Caja caja) {
        this.caja = caja;
    }

    public boolean estaAbierto() {
        return "Abierto".equalsIgnoreCase(estado);
    }

    public boolean estaPendienteCierre() {
        return "Pendiente Cierre".equalsIgnoreCase(estado);
    }
}
