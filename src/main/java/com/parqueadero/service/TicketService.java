package com.parqueadero.service;

import com.parqueadero.dao.*;
import com.parqueadero.dao.MensualidadDAO;
import com.parqueadero.model.*;
import com.parqueadero.model.Mensualidad;

import java.time.LocalDateTime;

import com.parqueadero.service.TurnoService;
import com.parqueadero.service.AutenticacionService;
import com.parqueadero.service.MensualidadService;
import com.parqueadero.service.AuditoriaService;
import java.util.List;

public class TicketService {
    private static TicketService instancia;
    private TicketDAO ticketDAO;
    private TurnoService turnoService;
    private CupoDAO cupoDAO;
    private UsuarioVehiculoDAO usuarioDAO;
    private TarifaService tarifaService;
    private MensualidadDAO mensualidadDAO;
    private AuditoriaService auditoriaService;

    private TicketService() {
        this.ticketDAO = new TicketDAO();
        this.turnoService = TurnoService.getInstancia();
        this.cupoDAO = new CupoDAO();
        this.usuarioDAO = new UsuarioVehiculoDAO();
        this.mensualidadDAO = new MensualidadDAO();
        this.tarifaService = TarifaService.getInstancia();
        this.auditoriaService = AuditoriaService.getInstancia();
    }

    public static TicketService getInstancia() {
        if (instancia == null) {
            instancia = new TicketService();
        }
        return instancia;
    }

    public Ticket registrarEntrada(String placa, String nombre,
                                   UsuarioVehiculo.TipoVehiculo tipoVehiculo,
                                   String correo, Integer cupoId, int empleadoId) {
        // Normalizar placa
        String placaUpper = placa.toUpperCase();

        // Validar turno abierto y obtener turno_id ANTES de crear usuario o cupo
        Empleado empleadoTurno = AutenticacionService.getInstancia().getEmpleadoActual();
        int turnoId = turnoService.obtenerTurnoIdActualObligatorio(empleadoTurno);

        // Primero verificar y desactivar mensualidades vencidas
        MensualidadService mensualidadService = MensualidadService.getInstancia();
        mensualidadService.verificarYDesactivarVencidas();

        // Validar que no haya ticket abierto para esta placa
        Ticket ticketAbierto = ticketDAO.obtenerTicketAbiertoPorPlaca(placaUpper);
        if (ticketAbierto != null) {
            throw new RuntimeException("Ya existe un ticket abierto para la placa: " + placaUpper);
        }

        // Buscar usuario por placa y por correo para respetar las restricciones UNIQUE de la BD
        UsuarioVehiculo usuarioPorPlaca = usuarioDAO.obtenerPorPlaca(placaUpper);
        UsuarioVehiculo usuarioPorCorreo = null;
        if (correo != null && !correo.isBlank()) {
            usuarioPorCorreo = usuarioDAO.obtenerPorCorreo(correo);
        }

        UsuarioVehiculo usuarioParaVerificar = usuarioPorPlaca != null ? usuarioPorPlaca : usuarioPorCorreo;

        if (usuarioParaVerificar != null) {
            // Usamos el servicio de mensualidades que ya creaste arriba
            boolean tieneMensualidadActiva = mensualidadService.tieneMensualidadActiva(usuarioParaVerificar.getId());

            if (tieneMensualidadActiva) {
                // Bloqueamos la creación del ticket
                throw new RuntimeException(
                        "Ya existe una mensualidad ACTIVA para la placa " + placaUpper +
                                ". No se puede registrar una entrada por ticket."
                );
            }
        }

        // VALIDAR CUPOS DISPONIBLES ANTES de guardar cualquier dato en la BD
        // Determinar el parqueadero para validar cupos disponibles
        Integer parqueaderoIdParaValidar = null;
        if (cupoId != null) {
            Cupo cupo = cupoDAO.obtenerPorId(cupoId);
            if (cupo == null || !cupo.isDisponible()) {
                throw new RuntimeException("El cupo seleccionado no está disponible");
            }
            // Validar que el cupo no esté en mantenimiento
            if (cupo.getEstado() == Cupo.Estado.Mantenimiento) {
                throw new RuntimeException("El cupo está en mantenimiento hasta nuevo aviso");
            }
            if (cupo.getParqueadero() != null) {
                parqueaderoIdParaValidar = cupo.getParqueadero().getId();
            }
        } else {
            // Si no hay cupo, usar el parqueadero del empleado
            Empleado empleado = AutenticacionService.getInstancia().getEmpleadoActual();
            if (empleado != null && empleado.getParqueadero() != null) {
                parqueaderoIdParaValidar = empleado.getParqueadero().getId();
            }
        }

        // Validar que haya cupos disponibles en el parqueadero ANTES de guardar datos
        if (parqueaderoIdParaValidar != null) {
            CupoService cupoService = CupoService.getInstancia();
            int cuposDisponibles = cupoService.contarDisponiblesPorParqueadero(parqueaderoIdParaValidar);
            if (cuposDisponibles <= 0) {
                throw new RuntimeException("No hay cupos disponibles en este parqueadero. Todos los cupos están ocupados.");
            }
            // Si se especificó un cupo específico, verificar que todavía esté disponible
            // (validación adicional por si otro proceso lo ocupó entre la validación anterior y ahora)
            if (cupoId != null) {
                Cupo cupoRevalidar = cupoDAO.obtenerPorId(cupoId);
                if (cupoRevalidar == null || !cupoRevalidar.isDisponible()) {
                    throw new RuntimeException("El cupo seleccionado ya no está disponible. Por favor, seleccione otro cupo.");
                }
            }
        }

        // AHORA SÍ: Crear o actualizar usuario SOLO después de validar cupos
        UsuarioVehiculo usuario;
        if (usuarioPorPlaca == null && usuarioPorCorreo == null) {
            // Caso 1: no existe ni la placa ni el correo -> crear usuario nuevo
            usuario = new UsuarioVehiculo();
            usuario.setPlaca(placaUpper);
            usuario.setNombre(nombre);
            usuario.setTipoVehiculo(tipoVehiculo);
            usuario.setCorreo(correo);
            usuarioDAO.crear(usuario);
        } else if (usuarioPorPlaca != null && (usuarioPorCorreo == null || usuarioPorCorreo.getId() == usuarioPorPlaca.getId())) {
            // Caso 2: la placa ya existe (y el correo es nuevo o coincide con el mismo usuario)
            usuario = usuarioPorPlaca;
            usuario.setNombre(nombre);
            usuario.setTipoVehiculo(tipoVehiculo);
            usuario.setCorreo(correo);
            usuarioDAO.actualizar(usuario);
        } else if (usuarioPorPlaca == null && usuarioPorCorreo != null) {
            // Caso 3: el correo ya existe pero con otra placa registrada
            throw new RuntimeException("El correo " + correo + " ya está registrado con la placa " + usuarioPorCorreo.getPlaca() + ".");
        } else {
            // Caso 4: placa y correo existen pero pertenecen a usuarios distintos
            throw new RuntimeException("La placa " + placaUpper + " y el correo " + correo + " pertenecen a usuarios diferentes. Verifique los datos.");
        }

        // Si se especificó un cupo, ocuparlo
        if (cupoId != null) {
            cupoDAO.ocuparCupo(cupoId);
        }

        // Crear ticket ligado al turno
        Ticket ticket = new Ticket(placaUpper, cupoId, empleadoId);
        ticket.setTurnoId(turnoId);
        ticket.setUsuarioId(usuario.getId());
        ticket.setFechaEntrada(LocalDateTime.now());

        // Asignar parqueadero_id al ticket
        // Si hay cupo, obtener su parqueadero
        if (cupoId != null) {
            Cupo cupo = cupoDAO.obtenerPorId(cupoId);
            if (cupo != null && cupo.getParqueadero() != null) {
                ticket.setParqueaderoId(cupo.getParqueadero().getId());
            }
        } else {
            // Si no hay cupo, usar el parqueadero del empleado
            Empleado empleado = AutenticacionService.getInstancia().getEmpleadoActual();
            if (empleado != null && empleado.getParqueadero() != null) {
                ticket.setParqueaderoId(empleado.getParqueadero().getId());
            }
        }

        Ticket ticketCreado = ticketDAO.crear(ticket);

        // Registrar auditoría
        String datosTicket = String.format("Placa: %s, Cupo: %s, Turno: %d, Parqueadero: %s",
                placaUpper, cupoId != null ? cupoId.toString() : "N/A", turnoId,
                ticketCreado.getParqueaderoId() != null ? ticketCreado.getParqueaderoId().toString() : "N/A");
        auditoriaService.registrarTicket("CREAR",
                String.format("Ticket creado para placa %s", placaUpper),
                ticketCreado.getId(), datosTicket);

        return ticketCreado;
    }


    public Ticket buscarTicketPorCodigo(String codigoTicket) {
        return ticketDAO.obtenerPorCodigo(codigoTicket);
    }

    public Ticket buscarTicketPorPlaca(String placa) {
        return ticketDAO.obtenerTicketAbiertoPorPlaca(placa);
    }

    public Ticket cerrarTicket(int ticketId, double valorPagado) {
        Ticket ticket = ticketDAO.obtenerPorId(ticketId);
        if (ticket == null) {
            throw new RuntimeException("Ticket no encontrado");
        }

        if (ticket.isCerrado()) {
            throw new RuntimeException("El ticket ya está cerrado");
        }

        // Calcular monto usando reglas de tarifa + mensualidad
        double montoCalculado = calcularMontoTicket(ticket);
        ticket.setMontoPagar(montoCalculado);

        // Cerrar ticket
        boolean cerrado = ticketDAO.cerrarTicket(ticketId, valorPagado);
        if (!cerrado) {
            throw new RuntimeException("Error al cerrar el ticket");
        }

        // Liberar cupo si existe
        if (ticket.getCupoId() != null) {
            Integer usuarioIdCerrar = ticket.getUsuarioId();
            boolean esMensualidad = false;
            if (usuarioIdCerrar != null) {
                Mensualidad mensualidad = mensualidadDAO.obtenerActivaPorUsuario(usuarioIdCerrar);
                esMensualidad = (mensualidad != null && mensualidad.estaActivaHoy());
            }

            if (esMensualidad) {
                // Para usuarios con mensualidad, el cupo queda reservado
                cupoDAO.reservarCupo(ticket.getCupoId());
            } else {
                // Para el resto, el cupo queda libre
                cupoDAO.liberarCupo(ticket.getCupoId());
            }
        }

        ticket.setFechaSalida(LocalDateTime.now());
        ticket.setValorPagado(valorPagado);

        // Registrar auditoría
        String datosCierre = String.format("Placa: %s, Monto calculado: $%.2f, Monto pagado: $%.2f, Cupo: %s",
                ticket.getPlaca(), montoCalculado, valorPagado,
                ticket.getCupoId() != null ? ticket.getCupoId().toString() : "N/A");
        auditoriaService.registrarTicket("CERRAR",
                String.format("Ticket cerrado para placa %s - Monto: $%.2f", ticket.getPlaca(), valorPagado),
                ticket.getId(), datosCierre);

        return ticket;
    }

    public List<Ticket> obtenerTicketsAbiertos() {
        Empleado empleado = AutenticacionService.getInstancia().getEmpleadoActual();
        if (empleado != null && AutenticacionService.getInstancia().esOperario() && empleado.getParqueadero() != null) {
            // Operario solo ve tickets de su parqueadero
            return ticketDAO.obtenerTicketsAbiertosPorParqueadero(empleado.getParqueadero().getId());
        }
        // Admin ve todos los tickets
        return ticketDAO.obtenerTicketsAbiertos();
    }

    public List<Ticket> obtenerTicketsPorFecha(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Empleado empleado = AutenticacionService.getInstancia().getEmpleadoActual();
        Integer parqueaderoId = null;
        if (empleado != null && AutenticacionService.getInstancia().esOperario() && empleado.getParqueadero() != null) {
            parqueaderoId = empleado.getParqueadero().getId();
        }
        return ticketDAO.obtenerTicketsPorFechaYParqueadero(fechaInicio, fechaFin, parqueaderoId);
    }

    public List<Ticket> obtenerTicketsPorEmpleado(int empleadoId, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return ticketDAO.obtenerTicketsPorEmpleado(empleadoId, fechaInicio, fechaFin);
    }

    public boolean anularTicket(int ticketId, String motivo) {
        Ticket ticket = ticketDAO.obtenerPorId(ticketId);
        if (ticket == null) {
            return false;
        }

        // Liberar cupo si existe
        if (ticket.getCupoId() != null && !ticket.isCerrado()) {
            cupoDAO.liberarCupo(ticket.getCupoId());
        }

        boolean anulado = ticketDAO.anularTicket(ticketId, motivo);

        // Registrar auditoría
        if (anulado) {
            auditoriaService.registrarTicket("ANULAR",
                    String.format("Ticket anulado para placa %s - Motivo: %s", ticket.getPlaca(), motivo),
                    ticketId, String.format("Motivo: %s", motivo));
        }

        return anulado;
    }


    public double calcularMontoTicket(Ticket ticket) {
        if (ticket == null) {
            return 0.0;
        }

        // 1) Si el usuario tiene mensualidad activa, no se cobra nada
        Integer usuarioId = ticket.getUsuarioId();
        if (usuarioId != null) {
            Mensualidad mensualidad = mensualidadDAO.obtenerActivaPorUsuario(usuarioId);
            if (mensualidad != null && mensualidad.estaActivaHoy()) {
                return 0.0;
            }
        }

        // 2) Calcular costo base por tiempo usando la tarifa global
        long minutos = ticket.getMinutosEstacionado();
        double base = tarifaService.calcularCosto(minutos);

        // 3) Ajustar según tipo de vehículo (precios distintos por tipo)
        UsuarioVehiculo usuario = ticket.getUsuario();
        if (usuario == null && ticket.getUsuarioId() != null) {
            usuario = usuarioDAO.obtenerPorId(ticket.getUsuarioId());
        }
        if (usuario == null) {
            return base;
        }

        double factor = tarifaService.obtenerFactorPorTipo(usuario.getTipoVehiculo());
        return base * factor;
    }
}

