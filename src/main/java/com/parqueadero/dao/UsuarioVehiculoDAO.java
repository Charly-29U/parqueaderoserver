package com.parqueadero.dao;

import com.parqueadero.model.UsuarioVehiculo;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioVehiculoDAO {

    public UsuarioVehiculo obtenerPorPlaca(String placa) {
        String sql = "SELECT id, placa, nombre, tipo_vehiculo, correo FROM usuarios WHERE placa = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, placa.toUpperCase());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                UsuarioVehiculo usuario = new UsuarioVehiculo();
                usuario.setId(rs.getInt("id"));
                usuario.setPlaca(rs.getString("placa"));
                usuario.setNombre(rs.getString("nombre"));
                usuario.setTipoVehiculo(UsuarioVehiculo.TipoVehiculo.valueOf(rs.getString("tipo_vehiculo")));
                usuario.setCorreo(rs.getString("correo"));
                return usuario;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public UsuarioVehiculo obtenerPorId(int id) {
        String sql = "SELECT id, placa, nombre, tipo_vehiculo, correo FROM usuarios WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                UsuarioVehiculo usuario = new UsuarioVehiculo();
                usuario.setId(rs.getInt("id"));
                usuario.setPlaca(rs.getString("placa"));
                usuario.setNombre(rs.getString("nombre"));
                usuario.setTipoVehiculo(UsuarioVehiculo.TipoVehiculo.valueOf(rs.getString("tipo_vehiculo")));
                usuario.setCorreo(rs.getString("correo"));
                return usuario;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public UsuarioVehiculo obtenerPorCorreo(String correo) {
        String sql = "SELECT id, placa, nombre, tipo_vehiculo, correo FROM usuarios WHERE correo = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, correo);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                UsuarioVehiculo usuario = new UsuarioVehiculo();
                usuario.setId(rs.getInt("id"));
                usuario.setPlaca(rs.getString("placa"));
                usuario.setNombre(rs.getString("nombre"));
                usuario.setTipoVehiculo(UsuarioVehiculo.TipoVehiculo.valueOf(rs.getString("tipo_vehiculo")));
                usuario.setCorreo(rs.getString("correo"));
                return usuario;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<UsuarioVehiculo> obtenerTodos() {
        List<UsuarioVehiculo> usuarios = new ArrayList<>();
        String sql = "SELECT id, placa, nombre, tipo_vehiculo, correo FROM usuarios ORDER BY placa";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                UsuarioVehiculo usuario = new UsuarioVehiculo();
                usuario.setId(rs.getInt("id"));
                usuario.setPlaca(rs.getString("placa"));
                usuario.setNombre(rs.getString("nombre"));
                usuario.setTipoVehiculo(UsuarioVehiculo.TipoVehiculo.valueOf(rs.getString("tipo_vehiculo")));
                usuario.setCorreo(rs.getString("correo"));
                usuarios.add(usuario);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return usuarios;
    }

    public boolean crear(UsuarioVehiculo usuario) {
        String sql = "INSERT INTO usuarios (placa, nombre, tipo_vehiculo, correo) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, usuario.getPlaca().toUpperCase());
            stmt.setString(2, usuario.getNombre());
            stmt.setString(3, usuario.getTipoVehiculo().name());
            stmt.setString(4, usuario.getCorreo());

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    usuario.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean actualizar(UsuarioVehiculo usuario) {
        String sql = "UPDATE usuarios SET nombre = ?, tipo_vehiculo = ?, correo = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario.getNombre());
            stmt.setString(2, usuario.getTipoVehiculo().name());
            stmt.setString(3, usuario.getCorreo());
            stmt.setInt(4, usuario.getId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean existePlaca(String placa) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE placa = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, placa.toUpperCase());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}

