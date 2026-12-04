package com.parqueadero.service;

import com.parqueadero.dao.CupoDAO;
import com.parqueadero.dao.MensualidadDAO;
import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Cupo;
import com.parqueadero.service.AuditoriaService;

import java.util.List;

public class MensualidadService {

    private static MensualidadService instancia;
    private MensualidadDAO mensualidadDAO;
    private AutenticacionService autenticacionService;
    private CupoDAO cupoDAO;
    private AuditoriaService auditoriaService;

    private MensualidadService() {
        mensualidadDAO = new MensualidadDAO();
        autenticacionService = AutenticacionService.getInstancia();
        cupoDAO = new CupoDAO();
        auditoriaService = AuditoriaService.getInstancia();
    }

    public static MensualidadService getInstancia() {
        if (instancia == null) {
            instancia = new MensualidadService();
        }
        return instancia;
    }

    /**
     * Lista todas las mensualidades, filtrando por parqueadero si el usuario es operario
     */
    public List<Mensualidad> listarTodos() {
        Empleado empleado = autenticacionService.getEmpleadoActual();
        if (empleado != null && autenticacionService.esOperario() && empleado.getParqueadero() != null) {
            // Operario solo ve mensualidades de su parqueadero
            return mensualidadDAO.listarPorParqueadero(empleado.getParqueadero().getId());
        }
        // Admin ve todas las mensualidades
        return mensualidadDAO.listarTodos();
    }

    /**
     * Método para Admin: listar mensualidades por parqueadero específico
     */
    public List<Mensualidad> listarPorParqueadero(Integer parqueaderoId) {
        return mensualidadDAO.listarPorParqueadero(parqueaderoId);
    }

    public Mensualidad obtenerActivaPorUsuario(int usuarioId) {
        return mensualidadDAO.obtenerActivaPorUsuario(usuarioId);
    }

    public Mensualidad obtenerActivaPorCupo(int cupoId) {
        return mensualidadDAO.obtenerActivaPorCupo(cupoId);
    }

    /**
     * Crea una mensualidad y asigna automáticamente el parqueadero_id del cupo
     */
    public boolean crear(Mensualidad mensualidad) {
        // Asignar parqueadero_id automáticamente desde el cupo
        if (mensualidad.getCupoId() != null) {
            var cupo = cupoDAO.obtenerPorId(mensualidad.getCupoId());
            if (cupo == null) {
                throw new RuntimeException("El cupo seleccionado no existe");
            }
            // Validar que el cupo no esté en mantenimiento
            if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
                throw new RuntimeException("El cupo está en mantenimiento hasta nuevo aviso");
            }
            if (cupo.getParqueadero() != null) {
                mensualidad.setParqueaderoId(cupo.getParqueadero().getId());

                // Validar que haya cupos disponibles en el parqueadero
                // Nota: Para mensualidades, el cupo puede estar "Reservado" pero aún así debe haber cupos disponibles
                // Contamos solo cupos "Libre" para asegurar que hay espacio
                int cuposDisponibles = cupoDAO.contarDisponiblesPorParqueadero(cupo.getParqueadero().getId());
                if (cuposDisponibles <= 0) {
                    throw new RuntimeException("No hay cupos disponibles en este parqueadero. Todos los cupos están ocupados.");
                }
            }
        }
        boolean creado = mensualidadDAO.crear(mensualidad);

        // Registrar auditoría
        if (creado) {
            String datos = String.format("Usuario ID: %d, Cupo ID: %d, Inicio: %s, Fin: %s, Valor: $%.2f",
                    mensualidad.getUsuarioId(), mensualidad.getCupoId(),
                    mensualidad.getFechaInicio() != null ? mensualidad.getFechaInicio().toString() : "N/A",
                    mensualidad.getFechaFin() != null ? mensualidad.getFechaFin().toString() : "N/A",
                    mensualidad.getValorPagado());
            auditoriaService.registrarMensualidad("CREAR",
                    String.format("Mensualidad creada - Usuario ID: %d, Cupo ID: %d",
                            mensualidad.getUsuarioId(), mensualidad.getCupoId()),
                    mensualidad.getId(), null, datos);
        }

        return creado;
    }

    public boolean desactivar(int id) {
        Mensualidad mensualidad = mensualidadDAO.obtenerPorId(id);
        boolean desactivado = mensualidadDAO.desactivar(id);

        // Registrar auditoría
        if (desactivado && mensualidad != null) {
            String datosAnteriores = String.format("Activo: true, Usuario ID: %d, Cupo ID: %d",
                    mensualidad.getUsuarioId(), mensualidad.getCupoId());
            auditoriaService.registrarMensualidad("ELIMINAR",
                    String.format("Mensualidad desactivada - ID: %d, Usuario ID: %d", id, mensualidad.getUsuarioId()),
                    id, datosAnteriores, "Activo: false");
        }

        return desactivado;
    }

    /**
     * Verifica y desactiva mensualidades vencidas, liberando los cupos asociados
     * @return Número de mensualidades desactivadas
     */
    public int verificarYDesactivarVencidas() {
        List<Mensualidad> vencidas = mensualidadDAO.obtenerVencidas();
        int contador = 0;

        for (Mensualidad mensualidad : vencidas) {
            // Desactivar la mensualidad
            if (mensualidadDAO.desactivar(mensualidad.getId())) {
                contador++;
                // Liberar el cupo asociado
                if (mensualidad.getCupoId() != null) {
                    cupoDAO.liberarCupo(mensualidad.getCupoId());
                }
            }
        }

        return contador;
    }

    /**
     * Verifica si un usuario tiene una mensualidad activa y vigente
     * @param usuarioId ID del usuario
     * @return true si tiene mensualidad activa y vigente, false en caso contrario
     */
    public boolean tieneMensualidadActiva(int usuarioId) {
        Mensualidad mensualidad = mensualidadDAO.obtenerActivaPorUsuario(usuarioId);
        if (mensualidad == null) {
            return false;
        }
        return mensualidad.estaActivaHoy();
    }

    /**
     * Renueva una mensualidad vencida o crea una nueva para un usuario
     * @param usuarioId ID del usuario
     * @param nuevaFechaInicio Nueva fecha de inicio
     * @param nuevaFechaFin Nueva fecha de fin
     * @param valorPagado Valor pagado por la renovación
     * @param turnoId ID del turno actual
     * @return true si se renovó correctamente, false en caso contrario
     */
    public boolean renovarMensualidad(int usuarioId, java.time.LocalDate nuevaFechaInicio,
                                      java.time.LocalDate nuevaFechaFin, double valorPagado, Integer turnoId) {
        // Buscar mensualidad existente (activa o vencida)
        Mensualidad mensualidadExistente = mensualidadDAO.obtenerActivaPorUsuario(usuarioId);

        // Si no hay activa, buscar la última mensualidad del usuario (puede estar vencida)
        if (mensualidadExistente == null) {
            // Buscar cualquier mensualidad del usuario para obtener el cupo
            List<Mensualidad> todas = mensualidadDAO.listarTodos();
            for (Mensualidad m : todas) {
                if (m.getUsuarioId() == usuarioId) {
                    mensualidadExistente = m;
                    break;
                }
            }
        }

        if (mensualidadExistente != null) {
            // Renovar la mensualidad existente
            mensualidadExistente.setFechaInicio(nuevaFechaInicio);
            mensualidadExistente.setFechaFin(nuevaFechaFin);
            mensualidadExistente.setActivo(true);
            mensualidadExistente.setValorPagado(valorPagado);
            mensualidadExistente.setFechaPago(java.time.LocalDateTime.now());
            if (turnoId != null) {
                mensualidadExistente.setTurnoId(turnoId);
            }

            // Si el cupo estaba liberado, reservarlo nuevamente
            if (mensualidadExistente.getCupoId() != null) {
                Cupo cupo = cupoDAO.obtenerPorId(mensualidadExistente.getCupoId());
                if (cupo != null && cupo.getEstado() == com.parqueadero.model.Cupo.Estado.Libre) {
                    cupoDAO.reservarCupo(mensualidadExistente.getCupoId());
                }
            }

            boolean actualizado = mensualidadDAO.actualizar(mensualidadExistente);

            // Registrar auditoría de renovación
            if (actualizado) {
                String datosAnteriores = String.format("Inicio: %s, Fin: %s, Activo: %s",
                        mensualidadExistente.getFechaInicio() != null ? mensualidadExistente.getFechaInicio().toString() : "N/A",
                        mensualidadExistente.getFechaFin() != null ? mensualidadExistente.getFechaFin().toString() : "N/A",
                        mensualidadExistente.isActivo());
                String datosNuevos = String.format("Inicio: %s, Fin: %s, Activo: true, Valor: $%.2f",
                        nuevaFechaInicio, nuevaFechaFin, valorPagado);
                auditoriaService.registrarMensualidad("RENOVAR",
                        String.format("Mensualidad renovada - Usuario ID: %d, Cupo ID: %d",
                                usuarioId, mensualidadExistente.getCupoId()),
                        mensualidadExistente.getId(), datosAnteriores, datosNuevos);
            }

            return actualizado;
        } else {
            // No hay mensualidad previa, no se puede renovar sin cupo
            return false;
        }
    }

    /**
     * Obtiene una mensualidad por su ID
     */
    public Mensualidad obtenerPorId(int id) {
        return mensualidadDAO.obtenerPorId(id);
    }

    /**
     * Obtiene todas las mensualidades vencidas
     */
    public List<Mensualidad> obtenerVencidas() {
        return mensualidadDAO.obtenerVencidas();
    }
}