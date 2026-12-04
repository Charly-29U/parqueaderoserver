package com.parqueadero.model;

public class Cupo {
    public enum Estado {
        Libre, Ocupado, Reservado, Mantenimiento
    }

    private int id;
    private String codigo;
    private boolean disponible;
    private Estado estado;
    private Parqueadero parqueadero; // sucursal a la que pertenece el cupo

    public Cupo() {
        this.estado = Estado.Libre;
        this.disponible = true;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
        this.disponible = (estado == Estado.Libre);
    }

    public Parqueadero getParqueadero() {
        return parqueadero;
    }

    public void setParqueadero(Parqueadero parqueadero) {
        this.parqueadero = parqueadero;
    }

    @Override
    public String toString() {
        String base = codigo + " - " + estado;
        if (parqueadero != null) {
            base += " (" + parqueadero.getNombre() + ")";
        }
        return base;
    }
}
