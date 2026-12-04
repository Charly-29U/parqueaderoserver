package com.parqueadero.model;

/**
 * Modelo que representa un rol dentro del sistema (por ejemplo, "admin" o "personal").
 * Se utiliza tanto para la autenticación como para aplicar permisos en la interfaz.
 */
public class Rol {

    private int id;
    private String nombre;

    // ==========================
    // Constructores
    // ==========================
    public Rol() {
    }

    public Rol(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    // ==========================
    // Getters y Setters
    // ==========================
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

    // ==========================
    // Métodos adicionales
    // ==========================
    @Override
    public String toString() {
        return nombre != null ? nombre : "Sin rol";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Rol)) return false;
        Rol otro = (Rol) obj;
        return id == otro.id && nombre.equalsIgnoreCase(otro.nombre);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}