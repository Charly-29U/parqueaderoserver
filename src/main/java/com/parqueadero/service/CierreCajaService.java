package com.parqueadero.service;

import com.parqueadero.dao.CierreCajaDAO;
import com.parqueadero.dao.TurnoDAO;
import com.parqueadero.model.CierreCaja;
import com.parqueadero.model.Turno;
import com.parqueadero.service.AuditoriaService;

import java.time.LocalDateTime;
import java.util.List;

public class CierreCajaService {

    private static CierreCajaService instancia;
    private final CierreCajaDAO cierreDAO;
    private final TurnoDAO turnoDAO;

    private CierreCajaService() {
        this.cierreDAO = new CierreCajaDAO();
        this.turnoDAO = new TurnoDAO();
    }

    public static CierreCajaService getInstancia() {
        if (instancia == null) {
            instancia = new CierreCajaService();
        }
        return instancia;
    }

    public CierreCaja registrarCierreTurno(int turnoId, double montoEsperado, double montoContado, String observaciones) {
        // Crear cierre en tabla correspondiente
        CierreCaja cierre = cierreDAO.crear(turnoId, montoEsperado, montoContado, observaciones);

        // Registrar auditoría
        String datosCierre = String.format("Turno ID: %d, Monto esperado: $%.2f, Monto contado: $%.2f, Diferencia: $%.2f",
                turnoId, montoEsperado, montoContado, montoEsperado - montoContado);
        AuditoriaService.getInstancia().registrarCierreCaja(
                "CREAR",
                String.format("Cierre de caja creado - Turno ID: %d, Diferencia: $%.2f", turnoId, montoEsperado - montoContado),
                cierre.getId(), null, datosCierre);

        return cierre;
    }

    public List<CierreCaja> listarPendientes() {
        return cierreDAO.listarPendientes();
    }

    public List<CierreCaja> listarPorFiltro(String estado, LocalDateTime desde, LocalDateTime hasta) {
        return cierreDAO.listarPorFiltro(estado, desde, hasta);
    }

    public void aprobarCierre(CierreCaja cierre, int adminId) {
        String datosAnteriores = String.format("Estado: %s, Monto esperado: $%.2f, Monto contado: $%.2f",
                cierre.getEstadoAprobacion(), cierre.getMontoEsperado(), cierre.getMontoContado());

        cierreDAO.aprobar(cierre.getId(), adminId);
        // Actualizar turno
        turnoDAO.actualizarEstado(cierre.getTurnoId(), "Cerrado Aprobado");

        // Registrar auditoría
        String datosNuevos = String.format("Estado: Aprobado, Admin ID: %d", adminId);
        AuditoriaService.getInstancia().registrarCierreCaja(
                "APROBAR",
                String.format("Cierre de caja aprobado - Turno ID: %d", cierre.getTurnoId()),
                cierre.getId(), datosAnteriores, datosNuevos);
    }

    public void rechazarCierre(CierreCaja cierre, int adminId) {
        String datosAnteriores = String.format("Estado: %s, Monto esperado: $%.2f, Monto contado: $%.2f",
                cierre.getEstadoAprobacion(), cierre.getMontoEsperado(), cierre.getMontoContado());

        cierreDAO.rechazar(cierre.getId(), adminId);
        turnoDAO.actualizarEstado(cierre.getTurnoId(), "Cerrado Rechazado");

        // Registrar auditoría
        String datosNuevos = String.format("Estado: Rechazado, Admin ID: %d", adminId);
        AuditoriaService.getInstancia().registrarCierreCaja(
                "RECHAZAR",
                String.format("Cierre de caja rechazado - Turno ID: %d", cierre.getTurnoId()),
                cierre.getId(), datosAnteriores, datosNuevos);
    }

    public CierreCaja obtenerPorTurno(int turnoId) {
        return cierreDAO.obtenerPorTurno(turnoId);
    }

    public void corregirCierre(int cierreId, double nuevoMontoContado, String nuevasObservaciones) {
        // Obtener cierre actual
        CierreCaja cierre = cierreDAO.obtenerPorId(cierreId);

        if (cierre == null) {
            throw new IllegalArgumentException("El cierre no existe.");
        }

        if (!cierre.getEstadoAprobacion().equalsIgnoreCase("Rechazado")) {
            throw new IllegalStateException("Solo se puede corregir un cierre RECHAZADO.");
        }

        String datosAnteriores = String.format("Estado: %s, Monto contado: $%.2f, Observaciones: %s",
                cierre.getEstadoAprobacion(), cierre.getMontoContado(),
                cierre.getObservacionesOperario() != null ? cierre.getObservacionesOperario() : "N/A");

        // Actualizar el cierre en la BD → lo deja en estado Pendiente
        cierreDAO.actualizarCierre(cierreId, nuevoMontoContado, nuevasObservaciones);

        // Restaurar el turno a estado Pendiente
        turnoDAO.actualizarEstado(cierre.getTurnoId(), "Cerrado Pendiente");

        // Registrar auditoría
        String datosNuevos = String.format("Estado: Pendiente, Monto contado corregido: $%.2f, Observaciones: %s",
                nuevoMontoContado, nuevasObservaciones);
        AuditoriaService.getInstancia().registrarCierreCaja(
                "CORREGIR",
                String.format("Cierre de caja corregido - Turno ID: %d, Nuevo monto: $%.2f",
                        cierre.getTurnoId(), nuevoMontoContado),
                cierreId, datosAnteriores, datosNuevos);
    }


    public boolean tieneCierrePendientePorEmpleado(int empleadoId) {
        return cierreDAO.existeCierrePendientePorEmpleado(empleadoId);
    }


}
