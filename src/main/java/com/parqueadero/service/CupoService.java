package com.parqueadero.service;

import com.parqueadero.dao.CupoDAO;
import com.parqueadero.model.Cupo;
import com.parqueadero.model.Empleado;

import java.util.List;

public class CupoService {
    private static CupoService instancia;
    private CupoDAO cupoDAO;
    private AutenticacionService autenticacionService;

    private CupoService() {
        this.cupoDAO = new CupoDAO();
        this.autenticacionService = AutenticacionService.getInstancia();
    }

    public static CupoService getInstancia() {
        if (instancia == null) {
            instancia = new CupoService();
        }
        return instancia;
    }

    /**
     * Obtiene todos los cupos, filtrando por parqueadero si el usuario es operario
     */
    public List<Cupo> obtenerTodos() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null && autenticacionService.esOperario() && empleado.getParqueadero() != null) {
            // Operario solo ve cupos de su parqueadero
            return cupoDAO.obtenerPorParqueadero(empleado.getParqueadero().getId());
        }
        // Admin ve todos los cupos
        return cupoDAO.obtenerTodos();
    }

    /**
     * Obtiene cupos disponibles, filtrando por parqueadero si el usuario es operario
     */
    public List<Cupo> obtenerDisponibles() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null && autenticacionService.esOperario() && empleado.getParqueadero() != null) {
            // Operario solo ve cupos disponibles de su parqueadero
            return cupoDAO.obtenerDisponiblesPorParqueadero(empleado.getParqueadero().getId());
        }
        // Admin ve todos los cupos disponibles
        return cupoDAO.obtenerDisponibles();
    }

    public Cupo obtenerPorId(int id) {
        return cupoDAO.obtenerPorId(id);
    }

    public Cupo obtenerPorCodigo(String codigo) {
        return cupoDAO.obtenerPorCodigo(codigo);
    }

    public int getCantidadDisponibles() {
        return obtenerDisponibles().size();
    }

    public int getCantidadOcupados() {
        List<Cupo> todos = obtenerTodos();
        return (int) todos.stream().filter(c -> !c.isDisponible()).count();
    }

    public int getCantidadTotal() {
        return obtenerTodos().size();
    }

    /**
     * Método para Admin: obtener cupos de un parqueadero específico
     */
    public List<Cupo> obtenerPorParqueadero(int parqueaderoId) {
        return cupoDAO.obtenerPorParqueadero(parqueaderoId);
    }

    /**
     * Método para Admin: crear un cupo asociado a un parqueadero
     */
    public boolean crear(Cupo cupo) {
        return cupoDAO.crear(cupo);
    }

    /**
     * Método para actualizar un cupo
     */
    public boolean actualizar(Cupo cupo) {
        return cupoDAO.actualizar(cupo);
    }

    /**
     * Obtiene cupos disponibles y reservados (útil para renovaciones de mensualidades)
     * Filtra por parqueadero si el usuario es operario
     */
    public List<Cupo> obtenerDisponiblesYReservados() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null && autenticacionService.esOperario() && empleado.getParqueadero() != null) {
            // Operario solo ve cupos disponibles y reservados de su parqueadero
            return cupoDAO.obtenerDisponiblesYReservadosPorParqueadero(empleado.getParqueadero().getId());
        }
        // Admin ve todos los cupos disponibles y reservados
        return cupoDAO.obtenerDisponiblesYReservados();
    }

    /**
     * Marca un cupo como en mantenimiento (solo admin)
     */
    public boolean marcarMantenimiento(int cupoId) {
        return cupoDAO.marcarMantenimiento(cupoId);
    }

    /**
     * Verifica si un cupo está en mantenimiento
     */
    public boolean estaEnMantenimiento(int cupoId) {
        Cupo cupo = cupoDAO.obtenerPorId(cupoId);
        return cupo != null && cupo.getEstado() == Cupo.Estado.Mantenimiento;
    }

    /**
     * Cuenta los cupos disponibles (Libre) por parqueadero
     * @param parqueaderoId ID del parqueadero
     * @return Cantidad de cupos disponibles
     */
    public int contarDisponiblesPorParqueadero(int parqueaderoId) {
        return cupoDAO.contarDisponiblesPorParqueadero(parqueaderoId);
    }
}

