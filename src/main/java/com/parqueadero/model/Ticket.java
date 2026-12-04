package com.parqueadero.model;

import java.time.LocalDateTime;

public class Ticket {
    private int id;
    private String placa;
    private LocalDateTime fechaEntrada;
    private LocalDateTime fechaSalida;
    private Double valorPagado;
    private Integer cupoId;
    private Integer usuarioId;
    private Integer empleadoId;
    private Integer turnoId;
    private Integer parqueaderoId; // Sucursal donde se generó el ticket
    private String estado;
    private String motivoAnulacion;
    
    // Relaciones (opcionales, para facilitar el acceso)
    private Cupo cupo;
    private UsuarioVehiculo usuario;
    private Empleado empleado;
    private Parqueadero parqueadero;
    
    // Campos calculados
    private String codigoTicket; // Generado para QR
    private long minutosEstacionado;
    private double montoPagar;

    public Ticket() {
        this.fechaEntrada = LocalDateTime.now();
        this.codigoTicket = generarCodigoTicket();
    }

    public Ticket(String placa, Integer cupoId, Integer empleadoId) {
        this();
        this.placa = placa;
        this.cupoId = cupoId;
        this.empleadoId = empleadoId;
    }

    private String generarCodigoTicket() {
        return "TKT" + System.currentTimeMillis() % 1000000;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getPlaca() {
        return placa;
    }

    public void setPlaca(String placa) {
        this.placa = placa;
    }

    public LocalDateTime getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(LocalDateTime fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public LocalDateTime getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDateTime fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public Double getValorPagado() {
        return valorPagado;
    }

    public void setValorPagado(Double valorPagado) {
        this.valorPagado = valorPagado;
    }

    public Integer getCupoId() {
        return cupoId;
    }

    public void setCupoId(Integer cupoId) {
        this.cupoId = cupoId;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getTurnoId() {
        return turnoId;
    }

    public void setTurnoId(Integer turnoId) {
        this.turnoId = turnoId;
    }

    public Integer getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(Integer empleadoId) {
        this.empleadoId = empleadoId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public Cupo getCupo() {
        return cupo;
    }

    public void setCupo(Cupo cupo) {
        this.cupo = cupo;
        if (cupo != null) {
            this.cupoId = cupo.getId();
        }
    }

    public UsuarioVehiculo getUsuario() {
        return usuario;
    }

    public void setUsuario(UsuarioVehiculo usuario) {
        this.usuario = usuario;
        if (usuario != null) {
            this.usuarioId = usuario.getId();
        }
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public void setEmpleado(Empleado empleado) {
        this.empleado = empleado;
        if (empleado != null) {
            this.empleadoId = empleado.getId();
        }
    }

    public Integer getParqueaderoId() {
        return parqueaderoId;
    }

    public void setParqueaderoId(Integer parqueaderoId) {
        this.parqueaderoId = parqueaderoId;
    }

    public Parqueadero getParqueadero() {
        return parqueadero;
    }

    public void setParqueadero(Parqueadero parqueadero) {
        this.parqueadero = parqueadero;
        if (parqueadero != null) {
            this.parqueaderoId = parqueadero.getId();
        }
    }

    public String getCodigoTicket() {
        return codigoTicket;
    }

    public void setCodigoTicket(String codigoTicket) {
        this.codigoTicket = codigoTicket;
    }

    public long getMinutosEstacionado() {
        if (fechaEntrada == null) {
            return 0;
        }
        LocalDateTime hasta = fechaSalida != null ? fechaSalida : LocalDateTime.now();
        return java.time.Duration.between(fechaEntrada, hasta).toMinutes();
    }

    public void setMinutosEstacionado(long minutosEstacionado) {
        this.minutosEstacionado = minutosEstacionado;
    }

    public double getMontoPagar() {
        return montoPagar;
    }

    public void setMontoPagar(double montoPagar) {
        this.montoPagar = montoPagar;
    }

    public boolean isCerrado() {
        return fechaSalida != null && valorPagado != null;
    }

    public String toJson() {
        return String.format(
            "{\"id\":%d,\"codigoTicket\":\"%s\",\"placa\":\"%s\",\"fechaEntrada\":\"%s\",\"cupoId\":%s,\"montoPagar\":%.2f}",
            id, codigoTicket, placa, fechaEntrada, cupoId != null ? cupoId : "null", montoPagar
        );
    }
}
