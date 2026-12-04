package com.parqueadero.model;

public class Empleado {
    private int id;
    private String nombre;
    private String usuario;
    private String contrasena;
    private Rol rol;
    private Parqueadero parqueadero; // sucursal donde trabaja

    public Empleado() {
    }

    public Empleado(int id, String nombre, String usuario, String contrasena, Rol rol) {
        this.id = id;
        this.nombre = nombre;
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.rol = rol;
    }

    public Empleado(int id, String nombre, String usuario, String contrasena, Rol rol, Parqueadero parqueadero) {
        this(id, nombre, usuario, contrasena, rol);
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

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public Parqueadero getParqueadero() {
        return parqueadero;
    }

    public void setParqueadero(Parqueadero parqueadero) {
        this.parqueadero = parqueadero;
    }

    @Override
    public String toString() {
        if (parqueadero != null) {
            return nombre + " (" + usuario + ") - " + parqueadero.getNombre();
        }
        return nombre + " (" + usuario + ")";
    }
}
