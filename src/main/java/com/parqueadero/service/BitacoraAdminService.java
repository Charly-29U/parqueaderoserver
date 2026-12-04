package com.parqueadero.service;

import com.parqueadero.dao.BitacoraAdminDAO;
import com.parqueadero.model.Empleado;

public class BitacoraAdminService {

    private static BitacoraAdminService instancia;
    private final BitacoraAdminDAO bitacoraAdminDAO;
    private final AutenticacionService autenticacionService;

    private BitacoraAdminService() {
        this.bitacoraAdminDAO = new BitacoraAdminDAO();
        this.autenticacionService = AutenticacionService.getInstancia();
    }

    public static BitacoraAdminService getInstancia() {
        if (instancia == null) {
            instancia = new BitacoraAdminService();
        }
        return instancia;
    }

    public void registrarAccion(String accion, String descripcion) {
        Empleado admin = autenticacionService.getEmpleadoActual();
        if (admin == null || admin.getRol() == null || !"admin".equalsIgnoreCase(admin.getRol().getNombre())) {
            return; // Solo se registran acciones realizadas por administradores
        }
        bitacoraAdminDAO.registrar(admin.getId(), accion, descripcion);
    }
}

