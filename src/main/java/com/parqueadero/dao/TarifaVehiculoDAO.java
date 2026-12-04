package com.parqueadero.dao;

import com.parqueadero.model.TarifaVehiculo;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TarifaVehiculoDAO {

    public TarifaVehiculo obtenerPorTipo(String tipoVehiculo) {
        String sql = "SELECT id, tipo_vehiculo, factor, precio_mensual FROM tarifas_vehiculo WHERE tipo_vehiculo = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, tipoVehiculo);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                TarifaVehiculo t = new TarifaVehiculo();
                t.setId(rs.getInt("id"));
                t.setTipoVehiculo(rs.getString("tipo_vehiculo"));
                t.setFactor(rs.getDouble("factor"));
                double pm = rs.getDouble("precio_mensual");
                if (!rs.wasNull()) {
                    t.setPrecioMensual(pm);
                }
                return t;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<TarifaVehiculo> listarTodas() {
        List<TarifaVehiculo> lista = new ArrayList<>();
        String sql = "SELECT id, tipo_vehiculo, factor, precio_mensual FROM tarifas_vehiculo ORDER BY tipo_vehiculo";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                TarifaVehiculo t = new TarifaVehiculo();
                t.setId(rs.getInt("id"));
                t.setTipoVehiculo(rs.getString("tipo_vehiculo"));
                t.setFactor(rs.getDouble("factor"));
                double pm = rs.getDouble("precio_mensual");
                if (!rs.wasNull()) {
                    t.setPrecioMensual(pm);
                }
                lista.add(t);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public boolean guardarOTActualizar(TarifaVehiculo tarifaVehiculo) {
        // Usamos INSERT ... ON DUPLICATE KEY UPDATE sobre tipo_vehiculo único
        String sql = "INSERT INTO tarifas_vehiculo (tipo_vehiculo, factor, precio_mensual) " +
                     "VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE factor = VALUES(factor), precio_mensual = VALUES(precio_mensual)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, tarifaVehiculo.getTipoVehiculo());
            stmt.setDouble(2, tarifaVehiculo.getFactor());

            if (tarifaVehiculo.getPrecioMensual() != null) {
                stmt.setDouble(3, tarifaVehiculo.getPrecioMensual());
            } else {
                stmt.setNull(3, Types.DECIMAL);
            }

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    tarifaVehiculo.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}