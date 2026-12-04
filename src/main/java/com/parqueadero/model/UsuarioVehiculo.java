package com.parqueadero.model;

public class UsuarioVehiculo {
    public enum TipoVehiculo {
        Carro, Moto, Bicicleta
    }

    private int id;
    private String placa;
    private String nombre;
    private TipoVehiculo tipoVehiculo;
    private String correo;

    public UsuarioVehiculo() {
    }

    public UsuarioVehiculo(int id, String placa, String nombre, TipoVehiculo tipoVehiculo, String correo) {
        this.id = id;
        this.placa = placa;
        this.nombre = nombre;
        this.tipoVehiculo = tipoVehiculo;
        this.correo = correo;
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public TipoVehiculo getTipoVehiculo() {
        return tipoVehiculo;
    }

    public void setTipoVehiculo(TipoVehiculo tipoVehiculo) {
        this.tipoVehiculo = tipoVehiculo;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    @Override
    public String toString() {
        return placa + " - " + nombre;
    }
}

