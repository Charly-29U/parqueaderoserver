package com.parqueadero.dao;

import com.parqueadero.model.Turno;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TurnoDAO {

    private Turno map(ResultSet rs) throws SQLException {
        Turno t = new Turno();
        t.setId(rs.getInt("id"));
        t.setEmpleadoId(rs.getInt("empleado_id"));
        t.setCajaId(rs.getInt("caja_id"));
        Timestamp fi = rs.getTimestamp("fecha_inicio");
        if (fi != null) t.setFechaInicio(fi.toLocalDateTime());
        Timestamp fc = rs.getTimestamp("fecha_cierre");
        if (fc != null) t.setFechaCierre(fc.toLocalDateTime());
        t.setMontoInicial(rs.getDouble("monto_inicial"));
        t.setMontoFinal(rs.getObject("monto_final") != null ? rs.getDouble("monto_final") : null);
        t.setEstado(rs.getString("estado"));
        return t;
    }

    public Turno crear(int empleadoId, int cajaId, double montoInicial) {
        String sql = "INSERT INTO turnos (empleado_id, caja_id, fecha_inicio, monto_inicial, estado) VALUES (?, ?, NOW(), ?, 'Abierto')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, empleadoId);
            stmt.setInt(2, cajaId);
            stmt.setDouble(3, montoInicial);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return obtenerPorId(id);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Turno obtenerPorId(int id) {
        String sql = "SELECT * FROM turnos WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Turno obtenerTurnoActivoPorCaja(int cajaId) {
        String sql = "SELECT * FROM turnos WHERE caja_id = ? AND estado IN ('Abierto','Pendiente Cierre') ORDER BY fecha_inicio DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cajaId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Turno obtenerTurnoAbiertoPorEmpleado(int empleadoId) {
        String sql = "SELECT * FROM turnos WHERE empleado_id = ? AND estado IN ('Abierto','Pendiente Cierre') ORDER BY fecha_inicio DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void actualizarCierreTurno(int turnoId, double montoFinal, String nuevoEstado) {
        String sql = "UPDATE turnos SET fecha_cierre = NOW(), monto_final = ?, estado = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, montoFinal);
            stmt.setString(2, nuevoEstado);
            stmt.setInt(3, turnoId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void actualizarEstado(int turnoId, String estado) {
        String sql = "UPDATE turnos SET estado = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, estado);
            stmt.setInt(2, turnoId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Turno> listarPorFiltro(Integer empleadoId, Integer cajaId, String estado) {
        StringBuilder sql = new StringBuilder("SELECT * FROM turnos WHERE 1=1 ");
        if (empleadoId != null) sql.append(" AND empleado_id = ").append(empleadoId);
        if (cajaId != null) sql.append(" AND caja_id = ").append(cajaId);
        if (estado != null && !estado.isEmpty()) {
            sql.append(" AND estado = '").append(estado.replace("'","''")).append("'");
        }
        sql.append(" ORDER BY fecha_inicio DESC");
        List<Turno> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString());
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public double calcularMontoEsperado(int turnoId) {
        double total = 0.0;
        String sqlTickets = "SELECT COALESCE(SUM(valor_pagado),0) FROM tickets WHERE turno_id = ? AND estado = 'Cerrado'";
        String sqlMens = "SELECT COALESCE(SUM(valor_pagado),0) FROM mensualidades WHERE turno_id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(sqlTickets)) {
                stmt.setInt(1, turnoId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) total += rs.getDouble(1);
                }
            }
            try (PreparedStatement stmt = conn.prepareStatement(sqlMens)) {
                stmt.setInt(1, turnoId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) total += rs.getDouble(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return total;
    }

    public Turno obtenerTurnoRechazadoPorEmpleado(int empleadoId) {
        String sql = """
        SELECT t.* 
        FROM turnos t
        JOIN cierres_caja c ON c.turno_id = t.id
        WHERE t.empleado_id = ?
          AND c.estado_aprobacion = 'Rechazado'
          AND t.estado = 'Cerrado Rechazado'
        ORDER BY t.fecha_inicio DESC
        LIMIT 1
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, empleadoId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return map(rs);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Obtiene o crea un turno permanente para el administrador.
     * Este turno siempre está abierto y se usa para todas las transacciones del admin.
     */
    public Turno obtenerOCrearTurnoPermanenteAdmin(int empleadoId, int cajaId) {
        // Primero intentar obtener un turno permanente abierto del admin
        String sqlBuscar = """
            SELECT * FROM turnos 
            WHERE empleado_id = ? 
            AND estado = 'Abierto' 
            AND fecha_cierre IS NULL
            ORDER BY fecha_inicio DESC 
            LIMIT 1
        """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlBuscar)) {
            stmt.setInt(1, empleadoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        // Si no existe, crear uno nuevo permanente
        String sqlCrear = """
            INSERT INTO turnos (empleado_id, caja_id, fecha_inicio, monto_inicial, estado) 
            VALUES (?, ?, NOW(), 0.00, 'Abierto')
        """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlCrear, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, empleadoId);
            stmt.setInt(2, cajaId);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return obtenerPorId(id);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

}
