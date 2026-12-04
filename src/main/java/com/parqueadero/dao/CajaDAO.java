package com.parqueadero.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.parqueadero.model.Caja;
import com.parqueadero.model.Empleado;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.model.Rol;
import com.parqueadero.util.DatabaseConnection;

public class CajaDAO {

    public static final String NOMBRE_CAJA_ADMIN = "Caja Administrador";

    private Caja map(ResultSet rs) throws SQLException {
        Caja c = new Caja();
        c.setId(rs.getInt("id"));
        c.setNombre(rs.getString("nombre"));
        c.setActiva(rs.getBoolean("activa"));
        try {
            int parqueaderoId = rs.getInt("parqueadero_id");
            if (!rs.wasNull()) {
                Parqueadero parqueadero = new Parqueadero();
                parqueadero.setId(parqueaderoId);
                try {
                    parqueadero.setNombre(rs.getString("parqueadero_nombre"));
                } catch (SQLException ignored) {}
                c.setParqueadero(parqueadero);
            }
        } catch (SQLException ignored) {}
        return c;
    }

    private Empleado mapEmpleado(ResultSet rs) throws SQLException {
        Empleado e = new Empleado();
        e.setId(rs.getInt("empleado_id"));
        e.setNombre(rs.getString("empleado_nombre"));
        e.setUsuario(rs.getString("empleado_usuario"));
        Rol rol = new Rol(rs.getInt("rol_id"), rs.getString("rol_nombre"));
        e.setRol(rol);
        return e;
    }

    public List<Caja> obtenerActivas() {
        List<Caja> lista = new ArrayList<>();
        String sql = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.activa = 1 AND c.nombre <> ?
            ORDER BY c.nombre
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, NOMBRE_CAJA_ADMIN);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(map(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public List<Caja> obtenerTodas() {
        List<Caja> lista = new ArrayList<>();
        String sql = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            ORDER BY c.nombre
        """;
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

    /**
     * Obtiene la caja reservada exclusivamente para operaciones del administrador.
     * Si no existe en la base de datos la crea automáticamente con estado inactivo.
     */
    public Caja obtenerOCrearCajaAdministrador() {
        String sqlBuscar = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.nombre = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlBuscar)) {
            stmt.setString(1, NOMBRE_CAJA_ADMIN);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Crear la caja del administrador asignada al parqueadero principal (id=1)
        String sqlInsert = "INSERT INTO cajas (nombre, activa, parqueadero_id) VALUES (?, 0, 1)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, NOMBRE_CAJA_ADMIN);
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

    public Caja obtenerPorId(int id) {
        String sql = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.id = ?
        """;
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

    public boolean crear(Caja caja) {
        String sql = "INSERT INTO cajas (nombre, activa, parqueadero_id) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, caja.getNombre());
            stmt.setBoolean(2, caja.isActiva());
            if (caja.getParqueadero() != null && caja.getParqueadero().getId() > 0) {
                stmt.setInt(3, caja.getParqueadero().getId());
            } else {
                // Si no se especifica parqueadero, usar el parqueadero principal (id=1)
                stmt.setInt(3, 1);
            }
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        caja.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean actualizar(Caja caja) {
        String sql = "UPDATE cajas SET nombre = ?, activa = ?, parqueadero_id = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, caja.getNombre());
            stmt.setBoolean(2, caja.isActiva());
            if (caja.getParqueadero() != null && caja.getParqueadero().getId() > 0) {
                stmt.setInt(3, caja.getParqueadero().getId());
            } else {
                stmt.setInt(3, 1); // Parqueadero principal por defecto
            }
            stmt.setInt(4, caja.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean eliminar(int id) {
        // Verificar que no haya turnos asociados a esta caja
        String sqlVerificar = "SELECT COUNT(*) FROM turnos WHERE caja_id = ? AND estado IN ('Abierto', 'Pendiente Cierre')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return false; // No se puede eliminar si hay turnos activos
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        // Eliminar asignaciones primero
        String sqlEliminarAsignaciones = "DELETE FROM empleado_caja WHERE caja_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlEliminarAsignaciones)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Eliminar la caja
        String sql = "DELETE FROM cajas WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Caja> obtenerCajasAsignadasAOperario(int empleadoId) {
        List<Caja> lista = new ArrayList<>();
        String sql = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            INNER JOIN empleado_caja ec ON c.id = ec.caja_id
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE ec.empleado_id = ? AND c.activa = 1 AND c.nombre <> ?
            ORDER BY c.nombre
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            stmt.setString(2, NOMBRE_CAJA_ADMIN);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(map(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public boolean asignarCajaAOperario(int empleadoId, int cajaId) {
        if (esCajaAdministrativa(cajaId)) {
            return false; // caja reservada
        }

        if (cajaTieneOperarioAsignado(cajaId)) {
            return false; // ya asignada
        }

        // Verificar si ya está asignada al mismo operario
        String sqlVerificar = "SELECT COUNT(*) FROM empleado_caja WHERE empleado_id = ? AND caja_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlVerificar)) {
            stmt.setInt(1, empleadoId);
            stmt.setInt(2, cajaId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return true; // Ya está asignada a ese operario
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        // Asignar
        String sql = "INSERT INTO empleado_caja (empleado_id, caja_id) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            stmt.setInt(2, cajaId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean desasignarCajaDeOperario(int empleadoId, int cajaId) {
        String sql = "DELETE FROM empleado_caja WHERE empleado_id = ? AND caja_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            stmt.setInt(2, cajaId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Integer> obtenerCajasAsignadasIds(int empleadoId) {
        List<Integer> lista = new ArrayList<>();
        String sql = "SELECT caja_id FROM empleado_caja WHERE empleado_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(rs.getInt("caja_id"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public boolean cajaTieneOperarioAsignado(int cajaId) {
        String sql = "SELECT COUNT(*) FROM empleado_caja WHERE caja_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cajaId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Empleado obtenerOperarioAsignadoACaja(int cajaId) {
        String sql = """
            SELECT e.id AS empleado_id, e.nombre AS empleado_nombre, e.usuario AS empleado_usuario,
                   r.id AS rol_id, r.nombre AS rol_nombre
            FROM empleado_caja ec
            JOIN empleados e ON e.id = ec.empleado_id
            JOIN roles r ON r.id = e.rol_id
            WHERE ec.caja_id = ?
            LIMIT 1
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cajaId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapEmpleado(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean operarioTieneCajaAsignada(int empleadoId) {
        String sql = "SELECT COUNT(*) FROM empleado_caja WHERE empleado_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, empleadoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Obtiene la primera caja asignada a un operario.
     * Si un operario tiene múltiples cajas asignadas, retorna la primera.
     * @param empleadoId ID del empleado
     * @return La primera caja asignada, o null si no tiene ninguna
     */
    public Caja obtenerCajaAsignadaAOperario(int empleadoId) {
        List<Caja> cajas = obtenerCajasAsignadasAOperario(empleadoId);
        if (cajas != null && !cajas.isEmpty()) {
            return cajas.get(0); // Retorna la primera caja asignada
        }
        return null;
    }

    public boolean esCajaAdministrativa(int cajaId) {
        Caja caja = obtenerPorId(cajaId);
        return caja != null && NOMBRE_CAJA_ADMIN.equalsIgnoreCase(caja.getNombre());
    }
    
    /**
     * Obtiene la caja asociada a un parqueadero (una caja por parqueadero)
     */
    public Caja obtenerCajaPorParqueadero(int parqueaderoId) {
        String sql = """
            SELECT c.id, c.nombre, c.activa, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cajas c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.parqueadero_id = ? AND c.activa = 1
            LIMIT 1
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, parqueaderoId);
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
}
