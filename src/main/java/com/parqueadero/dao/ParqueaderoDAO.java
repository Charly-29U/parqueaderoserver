package com.parqueadero.dao;

import com.parqueadero.model.Cupo;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ParqueaderoDAO {
    
    private CupoDAO cupoDAO;
    private CajaDAO cajaDAO;
    
    public ParqueaderoDAO() {
        this.cupoDAO = new CupoDAO();
        this.cajaDAO = new CajaDAO();
    }

    public List<Parqueadero> obtenerTodosActivos() {
        List<Parqueadero> lista = new ArrayList<>();
        String sql = "SELECT id, nombre, direccion, ciudad, activo, cantidad_cupos FROM parqueaderos WHERE activo = 1 ORDER BY nombre";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Parqueadero p = new Parqueadero();
                p.setId(rs.getInt("id"));
                p.setNombre(rs.getString("nombre"));
                p.setDireccion(rs.getString("direccion"));
                p.setCiudad(rs.getString("ciudad"));
                p.setActivo(rs.getBoolean("activo"));
                p.setCantidadCupos(rs.getInt("cantidad_cupos"));
                lista.add(p);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    public Parqueadero obtenerPorId(int id) {
        String sql = "SELECT id, nombre, direccion, ciudad, activo, cantidad_cupos FROM parqueaderos WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Parqueadero(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("direccion"),
                            rs.getString("ciudad"),
                            rs.getBoolean("activo"),
                            rs.getInt("cantidad_cupos")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    public List<Parqueadero> obtenerTodos() {
        List<Parqueadero> lista = new ArrayList<>();
        String sql = "SELECT id, nombre, direccion, ciudad, activo, cantidad_cupos FROM parqueaderos ORDER BY nombre";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Parqueadero p = new Parqueadero();
                p.setId(rs.getInt("id"));
                p.setNombre(rs.getString("nombre"));
                p.setDireccion(rs.getString("direccion"));
                p.setCiudad(rs.getString("ciudad"));
                p.setActivo(rs.getBoolean("activo"));
                p.setCantidadCupos(rs.getInt("cantidad_cupos"));
                lista.add(p);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    public boolean crear(Parqueadero parqueadero) {
        String sql = """
            INSERT INTO parqueaderos (nombre, direccion, ciudad, activo, cantidad_cupos)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, parqueadero.getNombre());
            stmt.setString(2, parqueadero.getDireccion());
            stmt.setString(3, parqueadero.getCiudad());
            stmt.setBoolean(4, parqueadero.isActivo());
            stmt.setInt(5, parqueadero.getCantidadCupos());

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        parqueadero.setId(rs.getInt(1));
                    }
                }
                // Crear cupos automáticamente
                crearCuposParaParqueadero(parqueadero.getId(), parqueadero.getCantidadCupos());
                // Crear caja automáticamente para el parqueadero
                crearCajaParaParqueadero(parqueadero);
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public boolean actualizar(Parqueadero parqueadero) {
        String sql = """
            UPDATE parqueaderos
            SET nombre = ?, direccion = ?, ciudad = ?, activo = ?, cantidad_cupos = ?
            WHERE id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, parqueadero.getNombre());
            stmt.setString(2, parqueadero.getDireccion());
            stmt.setString(3, parqueadero.getCiudad());
            stmt.setBoolean(4, parqueadero.isActivo());
            stmt.setInt(5, parqueadero.getCantidadCupos());
            stmt.setInt(6, parqueadero.getId());

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                // Ajustar cupos si la cantidad cambió
                ajustarCuposParaParqueadero(parqueadero.getId(), parqueadero.getCantidadCupos());
                return true;
            }
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
    
    /**
     * Crea los cupos para un parqueadero
     */
    private void crearCuposParaParqueadero(int parqueaderoId, int cantidadCupos) {
        // Obtener cantidad actual de cupos
        int cuposActuales = contarCuposPorParqueadero(parqueaderoId);
        
        // Crear solo los cupos que faltan
        int cuposACrear = cantidadCupos - cuposActuales;
        
        if (cuposACrear > 0) {
            // Obtener el siguiente número de cupo disponible globalmente para evitar conflictos
            int siguienteNumero = obtenerSiguienteNumeroCupo();
            
            for (int i = 1; i <= cuposACrear; i++) {
                Cupo cupo = new Cupo();
                // Usar un código único basado en el parqueadero y número secuencial
                cupo.setCodigo("P" + parqueaderoId + "-C" + String.format("%03d", siguienteNumero + i - 1));
                cupo.setDisponible(true);
                cupo.setEstado(Cupo.Estado.Libre);
                Parqueadero parqueadero = new Parqueadero();
                parqueadero.setId(parqueaderoId);
                cupo.setParqueadero(parqueadero);
                cupoDAO.crear(cupo);
            }
        }
    }
    
    /**
     * Obtiene el siguiente número disponible para un cupo (evita duplicados)
     */
    private int obtenerSiguienteNumeroCupo() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(codigo, '-C', -1) AS UNSIGNED)), 0) + 1 FROM cupos";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            // Si falla, usar un método más simple
            return contarCuposTotales() + 1;
        }
        return 1;
    }
    
    /**
     * Cuenta el total de cupos en el sistema
     */
    private int contarCuposTotales() {
        String sql = "SELECT COUNT(*) FROM cupos";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    
    /**
     * Ajusta los cupos cuando se actualiza la cantidad
     */
    private void ajustarCuposParaParqueadero(int parqueaderoId, int nuevaCantidad) {
        int cuposActuales = contarCuposPorParqueadero(parqueaderoId);
        
        if (nuevaCantidad > cuposActuales) {
            // Crear cupos adicionales
            crearCuposParaParqueadero(parqueaderoId, nuevaCantidad);
        }
        // Si nuevaCantidad < cuposActuales, no eliminamos cupos (pueden estar en uso)
    }
    
    /**
     * Cuenta los cupos existentes para un parqueadero
     */
    private int contarCuposPorParqueadero(int parqueaderoId) {
        String sql = "SELECT COUNT(*) FROM cupos WHERE parqueadero_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, parqueaderoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    
    /**
     * Crea automáticamente una caja para el parqueadero
     */
    private void crearCajaParaParqueadero(Parqueadero parqueadero) {
        // Verificar si ya existe una caja para este parqueadero
        String sqlVerificar = "SELECT COUNT(*) FROM cajas WHERE parqueadero_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {
            stmt.setInt(1, parqueadero.getId());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    // Ya existe una caja para este parqueadero
                    return;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return;
        }
        
        // Crear la caja
        String sql = "INSERT INTO cajas (nombre, activa, parqueadero_id) VALUES (?, 1, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "Caja " + parqueadero.getNombre());
            stmt.setInt(2, parqueadero.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean eliminar(int id) {
        // Verificar si hay registros relacionados antes de eliminar
        String sqlVerificar = """
            SELECT COUNT(*) FROM (
                SELECT 1 FROM empleados WHERE parqueadero_id = ?
                UNION ALL
                SELECT 1 FROM cupos WHERE parqueadero_id = ?
                UNION ALL
                SELECT 1 FROM tickets WHERE parqueadero_id = ?
                UNION ALL
                SELECT 1 FROM mensualidades WHERE parqueadero_id = ?
            ) AS relacionados
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {

            stmt.setInt(1, id);
            stmt.setInt(2, id);
            stmt.setInt(3, id);
            stmt.setInt(4, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    // Hay registros relacionados, no se puede eliminar
                    return false;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        // Si no hay registros relacionados, marcar como inactivo en lugar de eliminar
        String sql = "UPDATE parqueaderos SET activo = 0 WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
}
