package com.parqueadero.model;

import java.time.LocalDateTime;

public class CierreCaja {
    private int id;
    private int turnoId;
    private double montoEsperado;
    private double montoContado;
    private double diferencia;
    private String observacionesOperario;
    private String estadoAprobacion; // Pendiente, Aprobado, Rechazado
    private Integer administradorId;
    private LocalDateTime fechaAprobacion;
    private LocalDateTime fechaCreacion;
    // 🔹 NUEVOS CAMPOS
    private Double montoCorregido;               // Monto corregido ingresado por el operario
    private String observacionCorreccion;        // Explicación de la corrección
    private LocalDateTime fechaCorreccion;       // Fecha en que corrigió

    private Turno turno;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTurnoId() {
        return turnoId;
    }

    public void setTurnoId(int turnoId) {
        this.turnoId = turnoId;
    }

    public double getMontoEsperado() {
        return montoEsperado;
    }

    public void setMontoEsperado(double montoEsperado) {
        this.montoEsperado = montoEsperado;
    }

    public double getMontoContado() {
        return montoContado;
    }

    public void setMontoContado(double montoContado) {
        this.montoContado = montoContado;
    }

    public double getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(double diferencia) {
        this.diferencia = diferencia;
    }

    public String getObservacionesOperario() {
        return observacionesOperario;
    }

    public void setObservacionesOperario(String observacionesOperario) {
        this.observacionesOperario = observacionesOperario;
    }

    public String getEstadoAprobacion() {
        return estadoAprobacion;
    }

    public void setEstadoAprobacion(String estadoAprobacion) {
        this.estadoAprobacion = estadoAprobacion;
    }

    public Integer getAdministradorId() {
        return administradorId;
    }

    public void setAdministradorId(Integer administradorId) {
        this.administradorId = administradorId;
    }

    public LocalDateTime getFechaAprobacion() {
        return fechaAprobacion;
    }

    public void setFechaAprobacion(LocalDateTime fechaAprobacion) {
        this.fechaAprobacion = fechaAprobacion;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Double getMontoCorregido() {
        return montoCorregido;
    }

    public void setMontoCorregido(Double montoCorregido) {
        this.montoCorregido = montoCorregido;
    }

    public String getObservacionCorreccion() {
        return observacionCorreccion;
    }

    public void setObservacionCorreccion(String observacionCorreccion) {
        this.observacionCorreccion = observacionCorreccion;
    }

    public LocalDateTime getFechaCorreccion() {
        return fechaCorreccion;
    }

    public void setFechaCorreccion(LocalDateTime fechaCorreccion) {
        this.fechaCorreccion = fechaCorreccion;
    }

    public Turno getTurno() {
        return turno;
    }

    public void setTurno(Turno turno) {
        this.turno = turno;
    }
}
