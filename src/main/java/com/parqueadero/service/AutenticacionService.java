package com.parqueadero.service;

import com.parqueadero.dao.EmpleadoDAO;
import com.parqueadero.model.Empleado;

public class AutenticacionService {
    private static AutenticacionService instancia;
    private EmpleadoDAO empleadoDAO;
    private Empleado empleadoActual;

    private AutenticacionService() {
        this.empleadoDAO = new EmpleadoDAO();
    }

    public static AutenticacionService getInstancia() {
        if (instancia == null) {
            instancia = new AutenticacionService();
        }
        return instancia;
    }

    public Empleado autenticar(String usuario, String contrasena) {
        Empleado empleado = empleadoDAO.autenticar(usuario, contrasena);
        if (empleado != null) {
            this.empleadoActual = empleado;
        }
        return empleado;
    }

    public Empleado getEmpleadoActual() {
        return empleadoActual;
    }

    public void cerrarSesion() {
        this.empleadoActual = null;
    }

    public boolean esAdmin() {
        return empleadoActual != null &&
                empleadoActual.getRol() != null &&
                empleadoActual.getRol().getNombre().equalsIgnoreCase("admin");
    }

    public boolean esOperario() {
        return empleadoActual != null &&
                empleadoActual.getRol() != null &&
                empleadoActual.getRol().getNombre().equalsIgnoreCase("operario");
    }


    public com.parqueadero.model.Parqueadero getParqueaderoActual() {
        if (empleadoActual != null) {
            return empleadoActual.getParqueadero();
        }
        return null;
    }

}

