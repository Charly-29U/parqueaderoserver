package com.parqueadero.model;

public class Caja {
    private int id;
    private String nombre;
    private boolean activa;
    private Parqueadero parqueadero;

    public Caja() {}

    public Caja(int id, String nombre, boolean activa) {
        this.id = id;
        this.nombre = nombre;
        this.activa = activa;
    }

    public Caja(int id, String nombre, boolean activa, Parqueadero parqueadero) {
        this.id = id;
        this.nombre = nombre;
        this.activa = activa;
        this.parqueadero = parqueadero;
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

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }

    public Parqueadero getParqueadero() {
        return parqueadero;
    }

    public void setParqueadero(Parqueadero parqueadero) {
        this.parqueadero = parqueadero;
    }

    @Override
    public String toString() {
        return nombre + (activa ? "" : " (INACTIVA)");
    }
}
