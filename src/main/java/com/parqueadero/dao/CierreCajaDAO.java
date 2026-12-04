package com.parqueadero.dao;

import com.parqueadero.model.CierreCaja;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CierreCajaDAO {

    private CierreCaja map(ResultSet rs) throws SQLException {
        CierreCaja c = new CierreCaja();
        c.setId(rs.getInt("id"));
        c.setTurnoId(rs.getInt("turno_id"));
        c.setMontoEsperado(rs.getDouble("monto_esperado"));
        c.setMontoContado(rs.getDouble("monto_contado"));
        c.setDiferencia(rs.getDouble("diferencia"));
        c.setObservacionesOperario(rs.getString("observaciones_operario"));
        c.setEstadoAprobacion(rs.getString("estado_aprobacion"));

        Object adm = rs.getObject("administrador_id");
        c.setAdministradorId(adm != null ? rs.getInt("administrador_id") : null);

        Timestamp fa = rs.getTimestamp("fecha_aprobacion");
        if (fa != null) c.setFechaAprobacion(fa.toLocalDateTime());

        Timestamp fc = rs.getTimestamp("fecha_creacion");
        if (fc != null) c.setFechaCreacion(fc.toLocalDateTime());

        // ➕ NUEVOS CAMPOS
        c.setMontoCorregido(rs.getDouble("monto_corregido"));
        c.setObservacionCorreccion(rs.getString("observacion_correccion"));

        Timestamp fcor = rs.getTimestamp("fecha_correccion");
        if (fcor != null) c.setFechaCorreccion(fcor.toLocalDateTime());

        return c;
    }


    public CierreCaja crear(int turnoId, double montoEsperado, double montoContado, String observaciones) {
        double diferencia = montoContado - montoEsperado;
        String sql = "INSERT INTO cierres_caja (turno_id, monto_esperado, monto_contado, diferencia, observaciones_operario, estado_aprobacion, fecha_creacion) VALUES (?,?,?,?,?,'Pendiente',NOW())";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, turnoId);
            stmt.setDouble(2, montoEsperado);
            stmt.setDouble(3, montoContado);
            stmt.setDouble(4, diferencia);
            stmt.setString(5, observaciones);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return obtenerPorId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public CierreCaja obtenerPorTurno(int turnoId) {
        String sql = "SELECT * FROM cierres_caja WHERE turno_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, turnoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public CierreCaja obtenerPorId(int id) {
        String sql = "SELECT * FROM cierres_caja WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<CierreCaja> listarPendientes() {
        List<CierreCaja> lista = new ArrayList<>();
        String sql = "SELECT * FROM cierres_caja WHERE estado_aprobacion = 'Pendiente' ORDER BY fecha_creacion DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public List<CierreCaja> listarPorFiltro(String estadoAprobacion, LocalDateTime desde, LocalDateTime hasta) {
        StringBuilder sql = new StringBuilder("SELECT * FROM cierres_caja WHERE 1=1 ");
        if (estadoAprobacion != null && !estadoAprobacion.isEmpty()) {
            sql.append(" AND estado_aprobacion = '").append(estadoAprobacion.replace("'","''")).append("'");
        }
        if (desde != null) {
            sql.append(" AND fecha_creacion >= '").append(Timestamp.valueOf(desde)).append("'");
        }
        if (hasta != null) {
            sql.append(" AND fecha_creacion <= '").append(Timestamp.valueOf(hasta)).append("'");
        }
        sql.append(" ORDER BY fecha_creacion DESC");

        List<CierreCaja> lista = new ArrayList<>();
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

    public void aprobar(int cierreId, int adminId) {
        String sql = "UPDATE cierres_caja SET estado_aprobacion = 'Aprobado', administrador_id = ?, fecha_aprobacion = NOW() WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, adminId);
            stmt.setInt(2, cierreId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void rechazar(int cierreId, int adminId) {

        String sql = "UPDATE cierres_caja SET estado_aprobacion = 'Rechazado', administrador_id = ?, fecha_aprobacion = NOW() WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, adminId);
            stmt.setInt(2, cierreId);
            stmt.executeUpdate();

            // 🔥 Obtener el turno rechazado
            CierreCaja cierre = obtenerPorId(cierreId);

            // 🔥 Actualizar el turno a "Cerrado Rechazado"
            String sqlTurno = "UPDATE turnos SET estado = 'Cerrado Rechazado' WHERE id = ?";
            try (PreparedStatement stmt2 = conn.prepareStatement(sqlTurno)) {
                stmt2.setInt(1, cierre.getTurnoId());
                stmt2.executeUpdate();
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void actualizarCierre(int cierreId, double montoContado, String observaciones) {
        String sql = """
        UPDATE cierres_caja
        SET monto_corregido = ?, observacion_correccion = ?, estado_aprobacion = 'Pendiente', fecha_correccion = NOW(), administrador_id = NULL
        WHERE id = ?
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDouble(1, montoContado);
            stmt.setString(2, observaciones);
            stmt.setInt(3, cierreId);

            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar el cierre: " + e.getMessage(), e);
        }
    }

    public void guardarCorreccionRechazo(int turnoId, double montoCorregido, String observacion) {
        String sql = "UPDATE cierres_caja SET monto_corregido=?, observaciones=?, estado='Corregido' WHERE turno_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDouble(1, montoCorregido);
            stmt.setString(2, observacion);
            stmt.setInt(3, turnoId);

            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    public boolean existeCierrePendientePorEmpleado(int empleadoId) {
        String sql = """
            SELECT 1
            FROM cierres_caja cc
            INNER JOIN turnos t ON cc.turno_id = t.id
            WHERE t.empleado_id = ? 
              AND cc.estado_aprobacion = 'Pendiente'
            LIMIT 1
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, empleadoId);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


}
