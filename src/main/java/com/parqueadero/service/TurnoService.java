package com.parqueadero.service;

import java.util.List;

import com.parqueadero.dao.CajaDAO;
import com.parqueadero.dao.TurnoDAO;
import com.parqueadero.model.Caja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Turno;
import com.parqueadero.service.CierreCajaService;

public class TurnoService {

    private static TurnoService instancia;
    private final CajaDAO cajaDAO;
    private final TurnoDAO turnoDAO;
    private final CierreCajaService cierreCajaService;

    // Turno actual en memoria (por simplicidad, único usuario de escritorio)
    private Turno turnoActual;

    private TurnoService() {
        this.cajaDAO = new CajaDAO();
        this.turnoDAO = new TurnoDAO();
        this.cierreCajaService = CierreCajaService.getInstancia();
    }

    public static TurnoService getInstancia() {
        if (instancia == null) {
            instancia = new TurnoService();
        }
        return instancia;
    }

    public List<Caja> obtenerCajasActivas() {
        return cajaDAO.obtenerActivas();
    }

    public Turno getTurnoActual() {
        return turnoActual;
    }

    public void setTurnoActual(Turno turno) {
        this.turnoActual = turno;
    }

    public boolean hayTurnoAbiertoOPendienteEnCaja(int cajaId) {
        Turno existente = turnoDAO.obtenerTurnoActivoPorCaja(cajaId);
        return existente != null;
    }

    public Turno abrirTurno(Empleado empleado, Caja caja, double montoInicial) {
        if (empleado == null || caja == null) {
            throw new IllegalArgumentException("Empleado y caja son obligatorios");
        }

        // Los administradores no deben abrir turnos manualmente, tienen un turno permanente
        if (empleado.getRol() != null && "admin".equalsIgnoreCase(empleado.getRol().getNombre())) {
            throw new IllegalStateException("Los administradores no necesitan abrir turnos. Tienen un turno permanente asignado automáticamente.");
        }

        // Validar que no haya turno abierto/pendiente en la caja
        Turno turnoCaja = turnoDAO.obtenerTurnoActivoPorCaja(caja.getId());
        if (turnoCaja != null) {
            throw new IllegalStateException("La caja ya tiene un turno abierto o pendiente de cierre.");
        }

        // Validar que el empleado no tenga otro turno abierto
        Turno turnoEmpleado = turnoDAO.obtenerTurnoAbiertoPorEmpleado(empleado.getId());
        if (turnoEmpleado != null) {
            throw new IllegalStateException("El operario ya tiene un turno abierto o pendiente de cierre.");
        }

        Turno turnoRechazado = turnoDAO.obtenerTurnoRechazadoPorEmpleado(empleado.getId());
        if (turnoRechazado != null) {
            throw new IllegalStateException(
                    "No puedes abrir un nuevo turno porque tu último cierre fue RECHAZADO. " +
                            "Debes corregir el cierre anterior y solicitar una nueva revisión."
            );
        }

        // Validar que no tenga un cierre de caja PENDIENTE de aprobación
        if (cierreCajaService.tieneCierrePendientePorEmpleado(empleado.getId())) {
            throw new IllegalStateException(
                    "No puedes abrir un nuevo turno porque tienes un cierre de caja PENDIENTE de aprobación.\n" +
                            "Debes esperar a que el administrador revise y apruebe tu cierre."
            );
        }

        Turno creado = turnoDAO.crear(empleado.getId(), caja.getId(), montoInicial);
        this.turnoActual = creado;

        // Registrar auditoría
        String datosTurno = String.format("Caja: %s, Monto inicial: $%.2f", caja.getNombre(), montoInicial);
        com.parqueadero.service.AuditoriaService.getInstancia().registrarTurno(
                "ABRIR",
                String.format("Turno abierto - Caja: %s, Empleado: %s", caja.getNombre(), empleado.getNombre()),
                creado.getId(), datosTurno);

        return creado;
    }

    public void validarTurnoAbiertoParaTransaccion(Empleado empleado) {
        if (empleado == null) {
            throw new IllegalStateException("No hay empleado autenticado.");
        }

        // Si es admin, usar turno permanente preestablecido
        if (empleado.getRol() != null && "admin".equalsIgnoreCase(empleado.getRol().getNombre())) {
            Caja cajaAdmin = cajaDAO.obtenerOCrearCajaAdministrador();
            if (cajaAdmin == null) {
                throw new IllegalStateException("No existe caja disponible para el administrador.");
            }
            Turno turnoAdmin = turnoDAO.obtenerOCrearTurnoPermanenteAdmin(empleado.getId(), cajaAdmin.getId());
            if (turnoAdmin != null) {
                this.turnoActual = turnoAdmin;
                return;
            }
            throw new IllegalStateException("No se pudo obtener o crear el turno del administrador.");
        }

        // Para operarios, validar turno normal
        // Si en memoria hay turno, se usa
        if (turnoActual != null && turnoActual.estaAbierto() && turnoActual.getEmpleadoId() == empleado.getId()) {
            return;
        }
        // Si no, tratar de recuperar desde la BD (ej. sesión cerrada y vuelta a abrir)
        Turno turnoDB = turnoDAO.obtenerTurnoAbiertoPorEmpleado(empleado.getId());
        if (turnoDB != null && turnoDB.estaAbierto()) {
            this.turnoActual = turnoDB;
            return;
        }
        throw new IllegalStateException("Debes abrir un turno antes de registrar operaciones.");
    }

    public int obtenerTurnoIdActualObligatorio(Empleado empleado) {
        validarTurnoAbiertoParaTransaccion(empleado);
        return turnoActual.getId();
    }

    public double calcularMontoEsperadoTurnoActual() {
        if (turnoActual == null) {
            throw new IllegalStateException("No hay turno actual.");
        }
        return turnoDAO.calcularMontoEsperado(turnoActual.getId());
    }

    public void marcarTurnoPendienteCierre(double montoContado) {
        if (turnoActual == null) {
            throw new IllegalStateException("No hay turno actual.");
        }
        turnoDAO.actualizarCierreTurno(turnoActual.getId(), montoContado, "Pendiente Cierre");

        // Registrar auditoría
        String datosTurno = String.format("Monto contado: $%.2f, Estado: Pendiente Cierre", montoContado);
        com.parqueadero.service.AuditoriaService.getInstancia().registrarTurno(
                "CERRAR",
                String.format("Turno cerrado - ID: %d, Monto contado: $%.2f", turnoActual.getId(), montoContado),
                turnoActual.getId(), datosTurno);

        this.turnoActual = null; // sale de sesión para nuevas operaciones
    }



    public void actualizarEstadoTurnoDespuésDeAprobacion(int turnoId, String nuevoEstado) {
        turnoDAO.actualizarEstado(turnoId, nuevoEstado);
    }
}
