package com.parqueadero.dao;

import com.parqueadero.model.Tarifa;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TarifaDAO {

    public Tarifa obtenerActual() {
        String sql = "SELECT id, minutos, precio FROM tarifa ORDER BY id DESC LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                Tarifa tarifa = new Tarifa();
                tarifa.setId(rs.getInt("id"));
                tarifa.setMinutos(rs.getInt("minutos"));
                tarifa.setPrecio(rs.getDouble("precio"));
                return tarifa;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Tarifa> obtenerTodas() {
        List<Tarifa> tarifas = new ArrayList<>();
        String sql = "SELECT id, minutos, precio FROM tarifa ORDER BY id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Tarifa tarifa = new Tarifa();
                tarifa.setId(rs.getInt("id"));
                tarifa.setMinutos(rs.getInt("minutos"));
                tarifa.setPrecio(rs.getDouble("precio"));
                tarifas.add(tarifa);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tarifas;
    }

    public boolean actualizar(Tarifa tarifa) {
        String sql = "UPDATE tarifa SET minutos = ?, precio = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, tarifa.getMinutos());
            stmt.setDouble(2, tarifa.getPrecio());
            stmt.setInt(3, tarifa.getId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean crear(Tarifa tarifa) {
        String sql = "INSERT INTO tarifa (minutos, precio) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, tarifa.getMinutos());
            stmt.setDouble(2, tarifa.getPrecio());

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    tarifa.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}

