package com.parqueadero.service;

import com.parqueadero.dao.AuditoriaDAO;
import com.parqueadero.model.Auditoria;
import com.parqueadero.model.Empleado;

import java.time.LocalDateTime;
import java.util.List;

public class AuditoriaService {
    private static AuditoriaService instancia;
    private final AuditoriaDAO auditoriaDAO;
    private final AutenticacionService autenticacionService;

    private AuditoriaService() {
        this.auditoriaDAO = new AuditoriaDAO();
        this.autenticacionService = AutenticacionService.getInstancia();
    }

    public static AuditoriaService getInstancia() {
        if (instancia == null) {
            instancia = new AuditoriaService();
        }
        return instancia;
    }

    /**
     * Registra un evento de auditoría
     */
    public void registrarEvento(String tipoEvento, String categoria, String accion, 
                                String descripcion, String entidadTipo, Integer entidadId,
                                String datosAnteriores, String datosNuevos) {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado == null) {
            return; // No registrar si no hay usuario autenticado
        }

        Auditoria auditoria = new Auditoria();
        auditoria.setEmpleadoId(empleado.getId());
        auditoria.setEmpleadoNombre(empleado.getNombre());
        auditoria.setEmpleadoUsuario(empleado.getUsuario());
        auditoria.setRol(empleado.getRol() != null ? empleado.getRol().getNombre() : "desconocido");
        auditoria.setTipoEvento(tipoEvento);
        auditoria.setCategoria(categoria);
        auditoria.setAccion(accion);
        auditoria.setDescripcion(descripcion);
        auditoria.setEntidadTipo(entidadTipo);
        auditoria.setEntidadId(entidadId);
        auditoria.setDatosAnteriores(datosAnteriores);
        auditoria.setDatosNuevos(datosNuevos);
        auditoria.setFechaRegistro(LocalDateTime.now());
        auditoria.setIpAddress(obtenerIpAddress());
        
        if (empleado.getParqueadero() != null) {
            auditoria.setParqueaderoId(empleado.getParqueadero().getId());
        }

        // Ejecutar en hilo separado para no bloquear la operación principal
        new Thread(() -> auditoriaDAO.registrar(auditoria)).start();
    }

    /**
     * Métodos de conveniencia para diferentes tipos de eventos
     */
    public void registrarLogin(boolean exitoso, String mensaje) {
        registrarEvento(
            exitoso ? "LOGIN_EXITOSO" : "LOGIN_FALLIDO",
            "AUTENTICACION",
            exitoso ? "Inicio de sesión" : "Intento de inicio de sesión fallido",
            mensaje,
            "SESION", null, null, null
        );
    }

    public void registrarLogout() {
        registrarEvento(
            "LOGOUT",
            "AUTENTICACION",
            "Cierre de sesión",
            "Usuario cerró sesión",
            "SESION", null, null, null
        );
    }

    public void registrarTicket(String accion, String descripcion, Integer ticketId, String datos) {
        registrarEvento(
            accion.equals("CREAR") ? "TICKET_CREADO" : 
            accion.equals("CERRAR") ? "TICKET_CERRADO" : 
            accion.equals("ANULAR") ? "TICKET_ANULADO" : "TICKET_MODIFICADO",
            "TICKETS",
            accion,
            descripcion,
            "TICKET", ticketId, null, datos
        );
    }

    public void registrarMensualidad(String accion, String descripcion, Integer mensualidadId, 
                                     String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("CREAR") ? "MENSUALIDAD_CREADA" : 
            accion.equals("RENOVAR") ? "MENSUALIDAD_RENOVADA" : 
            accion.equals("ELIMINAR") ? "MENSUALIDAD_ELIMINADA" : "MENSUALIDAD_MODIFICADA",
            "MENSUALIDADES",
            accion,
            descripcion,
            "MENSUALIDAD", mensualidadId, datosAnteriores, datosNuevos
        );
    }

    public void registrarUsuario(String accion, String descripcion, Integer usuarioId, 
                                 String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("CREAR") ? "USUARIO_CREADO" : 
            accion.equals("ELIMINAR") ? "USUARIO_ELIMINADO" : "USUARIO_MODIFICADO",
            "USUARIOS",
            accion,
            descripcion,
            "USUARIO", usuarioId, datosAnteriores, datosNuevos
        );
    }

    public void registrarTarifa(String accion, String descripcion, Integer tarifaId, 
                                String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("CREAR") ? "TARIFA_CREADA" : 
            accion.equals("ELIMINAR") ? "TARIFA_ELIMINADA" : "TARIFA_MODIFICADA",
            "TARIFAS",
            accion,
            descripcion,
            "TARIFA", tarifaId, datosAnteriores, datosNuevos
        );
    }

    public void registrarEmpleado(String accion, String descripcion, Integer empleadoId, 
                                  String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("CREAR") ? "EMPLEADO_CREADO" : 
            accion.equals("ELIMINAR") ? "EMPLEADO_ELIMINADO" : "EMPLEADO_MODIFICADO",
            "EMPLEADOS",
            accion,
            descripcion,
            "EMPLEADO", empleadoId, datosAnteriores, datosNuevos
        );
    }

    public void registrarCupo(String accion, String descripcion, Integer cupoId, 
                              String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("CREAR") ? "CUPO_CREADO" : 
            accion.equals("ELIMINAR") ? "CUPO_ELIMINADO" : "CUPO_MODIFICADO",
            "CUPOS",
            accion,
            descripcion,
            "CUPO", cupoId, datosAnteriores, datosNuevos
        );
    }

    public void registrarTurno(String accion, String descripcion, Integer turnoId, String datos) {
        registrarEvento(
            accion.equals("ABRIR") ? "TURNO_ABIERTO" : "TURNO_CERRADO",
            "TURNOS",
            accion,
            descripcion,
            "TURNO", turnoId, null, datos
        );
    }

    public void registrarCierreCaja(String accion, String descripcion, Integer cierreId, 
                                     String datosAnteriores, String datosNuevos) {
        registrarEvento(
            accion.equals("APROBAR") ? "CIERRE_APROBADO" : 
            accion.equals("RECHAZAR") ? "CIERRE_RECHAZADO" : 
            accion.equals("CORREGIR") ? "CIERRE_CORREGIDO" : "CIERRE_CREADO",
            "CIERRES_CAJA",
            accion,
            descripcion,
            "CIERRE_CAJA", cierreId, datosAnteriores, datosNuevos
        );
    }

    public void registrarConfiguracion(String accion, String descripcion, String datosAnteriores, 
                                      String datosNuevos) {
        registrarEvento(
            "CONFIGURACION_MODIFICADA",
            "CONFIGURACION",
            accion,
            descripcion,
            "CONFIGURACION", null, datosAnteriores, datosNuevos
        );
    }

    /**
     * Métodos de búsqueda
     */
    public List<Auditoria> buscar(LocalDateTime fechaInicio, LocalDateTime fechaFin, 
                                 String rol, String tipoEvento, String categoria,
                                 Integer empleadoId, String busquedaTexto, 
                                 Integer parqueaderoId, int offset, int limit) {
        return auditoriaDAO.buscar(fechaInicio, fechaFin, rol, tipoEvento, categoria,
                                  empleadoId, busquedaTexto, parqueaderoId, offset, limit);
    }

    public int contar(LocalDateTime fechaInicio, LocalDateTime fechaFin, 
                     String rol, String tipoEvento, String categoria,
                     Integer empleadoId, String busquedaTexto, 
                     Integer parqueaderoId) {
        return auditoriaDAO.contar(fechaInicio, fechaFin, rol, tipoEvento, categoria,
                                   empleadoId, busquedaTexto, parqueaderoId);
    }

    public List<String> obtenerTiposEvento() {
        return auditoriaDAO.obtenerTiposEvento();
    }

    public List<String> obtenerCategorias() {
        return auditoriaDAO.obtenerCategorias();
    }

    /**
     * Obtiene la dirección IP del sistema (simplificado)
     */
    private String obtenerIpAddress() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "N/A";
        }
    }
}

