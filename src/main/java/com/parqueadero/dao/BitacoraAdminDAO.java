package com.parqueadero.dao;

import com.parqueadero.model.BitacoraAdmin;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BitacoraAdminDAO {

    public void registrar(int adminId, String accion, String descripcion) {
        String sql = "INSERT INTO bitacora_admin (admin_id, accion, descripcion) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, adminId);
            stmt.setString(2, accion);
            stmt.setString(3, descripcion);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<BitacoraAdmin> listar() {
        String sql = "SELECT id, admin_id, accion, descripcion, fecha_registro FROM bitacora_admin ORDER BY fecha_registro DESC";
        List<BitacoraAdmin> registros = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                BitacoraAdmin b = new BitacoraAdmin();
                b.setId(rs.getInt("id"));
                b.setAdminId(rs.getInt("admin_id"));
                b.setAccion(rs.getString("accion"));
                b.setDescripcion(rs.getString("descripcion"));
                Timestamp ts = rs.getTimestamp("fecha_registro");
                if (ts != null) {
                    b.setFechaRegistro(ts.toLocalDateTime());
                }
                registros.add(b);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return registros;
    }
}

