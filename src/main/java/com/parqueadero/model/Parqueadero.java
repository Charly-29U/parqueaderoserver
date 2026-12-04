package com.parqueadero.model;

public class Parqueadero {
    private int id;
    private String nombre;
    private String direccion;
    private String ciudad;
    private boolean activo;
    private int cantidadCupos;

    public Parqueadero() {
        this.cantidadCupos = 0;
    }

    public Parqueadero(int id, String nombre, String direccion, String ciudad, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.activo = activo;
        this.cantidadCupos = 0;
    }

    public Parqueadero(int id, String nombre, String direccion, String ciudad, boolean activo, int cantidadCupos) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.activo = activo;
        this.cantidadCupos = cantidadCupos;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public int getCantidadCupos() {
        return cantidadCupos;
    }

    public void setCantidadCupos(int cantidadCupos) {
        this.cantidadCupos = cantidadCupos;
    }

    @Override
    public String toString() {
        if (ciudad != null && !ciudad.isBlank()) {
            return nombre + " - " + ciudad;
        }
        return nombre;
    }
}
