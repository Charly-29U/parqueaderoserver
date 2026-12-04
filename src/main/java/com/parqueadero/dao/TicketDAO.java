package com.parqueadero.dao;

import com.parqueadero.model.Ticket;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TicketDAO {

    public Ticket crear(Ticket ticket) {
        String sql = """
            INSERT INTO tickets (placa, fecha_entrada, cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, ticket.getPlaca().toUpperCase());
            stmt.setTimestamp(2, Timestamp.valueOf(ticket.getFechaEntrada()));
            stmt.setObject(3, ticket.getCupoId(), Types.INTEGER);
            stmt.setObject(4, ticket.getUsuarioId(), Types.INTEGER);
            stmt.setInt(5, ticket.getEmpleadoId());
            if (ticket.getTurnoId() != null) {
                stmt.setInt(6, ticket.getTurnoId());
            } else {
                stmt.setNull(6, java.sql.Types.INTEGER);
            }
            if (ticket.getParqueaderoId() != null) {
                stmt.setInt(7, ticket.getParqueaderoId());
            } else {
                stmt.setNull(7, java.sql.Types.INTEGER);
            }

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    ticket.setId(rs.getInt(1));
                    ticket.setCodigoTicket("TKT" + String.format("%06d", ticket.getId()));
                }
                return ticket;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Ticket obtenerPorId(int id) {
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapearTicket(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Ticket obtenerPorCodigo(String codigoTicket) {
        // El código es TKT + id
        try {
            int id = Integer.parseInt(codigoTicket.replace("TKT", ""));
            return obtenerPorId(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Ticket obtenerTicketAbiertoPorPlaca(String placa) {
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE placa = ? AND fecha_salida IS NULL AND estado = 'Abierto'
            ORDER BY fecha_entrada DESC
            LIMIT 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, placa.toUpperCase());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapearTicket(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean cerrarTicket(int ticketId, double valorPagado) {
        String sql = "UPDATE tickets SET fecha_salida = ?, valor_pagado = ?, estado = 'Cerrado' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            stmt.setDouble(2, valorPagado);
            stmt.setInt(3, ticketId);

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Ticket> obtenerTicketsAbiertos() {
        List<Ticket> tickets = new ArrayList<>();
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE fecha_salida IS NULL AND estado = 'Abierto'
            ORDER BY fecha_entrada DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                tickets.add(mapearTicket(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    public List<Ticket> obtenerTicketsAbiertosPorParqueadero(int parqueaderoId) {
        List<Ticket> tickets = new ArrayList<>();
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE fecha_salida IS NULL AND estado = 'Abierto' AND parqueadero_id = ?
            ORDER BY fecha_entrada DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, parqueaderoId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                tickets.add(mapearTicket(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    public List<Ticket> obtenerTicketsPorFecha(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Ticket> tickets = new ArrayList<>();
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ?
            ORDER BY fecha_entrada DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                tickets.add(mapearTicket(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    public List<Ticket> obtenerTicketsPorFechaYParqueadero(LocalDateTime fechaInicio, LocalDateTime fechaFin, Integer parqueaderoId) {
        List<Ticket> tickets = new ArrayList<>();
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ? AND (? IS NULL OR parqueadero_id = ?)
            ORDER BY fecha_entrada DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            if (parqueaderoId != null) {
                stmt.setInt(3, parqueaderoId);
                stmt.setInt(4, parqueaderoId);
            } else {
                stmt.setNull(3, Types.INTEGER);
                stmt.setNull(4, Types.INTEGER);
            }
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                tickets.add(mapearTicket(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    public List<Ticket> obtenerTicketsPorEmpleado(int empleadoId, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Ticket> tickets = new ArrayList<>();
        String sql = """
            SELECT id, placa, fecha_entrada, fecha_salida, valor_pagado, 
                   estado, motivo_anulacion,
                   cupo_id, usuario_id, empleado_id, turno_id, parqueadero_id
            FROM tickets
            WHERE empleado_id = ? AND fecha_entrada BETWEEN ? AND ?
            ORDER BY fecha_entrada DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, empleadoId);
            stmt.setTimestamp(2, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                tickets.add(mapearTicket(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tickets;
    }

    public boolean anularTicket(int ticketId, String motivo) {
        // Marcamos el ticket como ANULADO sin borrarlo y liberamos su ciclo temporal
        // Dejamos fecha_salida con la hora actual y valor_pagado en 0 para que no cuente como ingreso.
        String sql = "UPDATE tickets SET estado = 'Anulado', motivo_anulacion = ?, fecha_salida = NOW(), valor_pagado = 0 WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, motivo);
            stmt.setInt(2, ticketId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Ticket mapearTicket(ResultSet rs) throws SQLException {
        Ticket ticket = new Ticket();
        ticket.setId(rs.getInt("id"));
        ticket.setPlaca(rs.getString("placa"));

        Timestamp tsEntrada = rs.getTimestamp("fecha_entrada");
        if (tsEntrada != null) {
            ticket.setFechaEntrada(tsEntrada.toLocalDateTime());
        }

        Timestamp tsSalida = rs.getTimestamp("fecha_salida");
        if (tsSalida != null) {
            ticket.setFechaSalida(tsSalida.toLocalDateTime());
        }

        ticket.setValorPagado(rs.getObject("valor_pagado", Double.class));
        ticket.setEstado(rs.getString("estado"));
        ticket.setMotivoAnulacion(rs.getString("motivo_anulacion"));
        ticket.setCupoId(rs.getObject("cupo_id", Integer.class));
        ticket.setUsuarioId(rs.getObject("usuario_id", Integer.class));
        ticket.setEmpleadoId(rs.getInt("empleado_id"));
        ticket.setTurnoId(rs.getObject("turno_id", Integer.class));
        
        try {
            Integer parqueaderoId = rs.getObject("parqueadero_id", Integer.class);
            ticket.setParqueaderoId(parqueaderoId);
        } catch (SQLException ignored) {
            // Si la columna no existe en el SELECT, no pasa nada
        }
        
        ticket.setCodigoTicket("TKT" + String.format("%06d", ticket.getId()));

        return ticket;
    }
}

