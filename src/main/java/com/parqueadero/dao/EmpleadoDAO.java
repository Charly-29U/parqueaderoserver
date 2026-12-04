package com.parqueadero.dao;

import com.parqueadero.model.Empleado;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.model.Rol;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EmpleadoDAO {

    private Empleado mapearEmpleado(ResultSet rs) throws SQLException {
        Rol rol = new Rol(rs.getInt("rol_id"), rs.getString("rol_nombre"));

        Integer parqueaderoId = null;
        try {
            parqueaderoId = rs.getInt("parqueadero_id");
            if (rs.wasNull()) {
                parqueaderoId = null;
            }
        } catch (SQLException ignored) {
            // columna no presente en el SELECT
        }

        Parqueadero parqueadero = null;
        if (parqueaderoId != null) {
            parqueadero = new Parqueadero();
            parqueadero.setId(parqueaderoId);
            try {
                parqueadero.setNombre(rs.getString("parqueadero_nombre"));
                parqueadero.setDireccion(rs.getString("parqueadero_direccion"));
                parqueadero.setCiudad(rs.getString("parqueadero_ciudad"));
                parqueadero.setActivo(rs.getBoolean("parqueadero_activo"));
                // Intentar obtener cantidad_cupos, si no existe usar 0
                try {
                    int cantidadCupos = rs.getInt("parqueadero_cantidad_cupos");
                    if (rs.wasNull()) {
                        cantidadCupos = 0;
                    }
                    parqueadero.setCantidadCupos(cantidadCupos);
                } catch (SQLException e) {
                    // Si la columna no existe, usar 0 como valor por defecto
                    parqueadero.setCantidadCupos(0);
                }
            } catch (SQLException ignored) {
                // si no se seleccionaron estos campos no pasa nada
            }
        }

        Empleado empleado = new Empleado(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("usuario"),
                rs.getString("contrasena"),
                rol,
                parqueadero
        );
        return empleado;
    }

    public Empleado autenticar(String usuario, String contrasena) {
        // Intentar primero con cantidad_cupos
        String sql = """
            SELECT e.id, e.nombre, e.usuario, e.contrasena,
                   r.id AS rol_id, r.nombre AS rol_nombre,
                   e.parqueadero_id,
                   p.nombre AS parqueadero_nombre,
                   p.direccion AS parqueadero_direccion,
                   p.ciudad AS parqueadero_ciudad,
                   p.activo AS parqueadero_activo,
                   p.cantidad_cupos AS parqueadero_cantidad_cupos
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            WHERE e.usuario = ? AND e.contrasena = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.setString(2, contrasena);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearEmpleado(rs);
                }
            }
        } catch (SQLException e) {
            // Si falla porque no existe la columna cantidad_cupos, intentar sin ella
            if (e.getMessage() != null && e.getMessage().contains("cantidad_cupos")) {
                return autenticarSinCantidadCupos(usuario, contrasena);
            }
            e.printStackTrace();
        }
        return null;
    }
    
    private Empleado autenticarSinCantidadCupos(String usuario, String contrasena) {
        String sql = """
            SELECT e.id, e.nombre, e.usuario, e.contrasena,
                   r.id AS rol_id, r.nombre AS rol_nombre,
                   e.parqueadero_id,
                   p.nombre AS parqueadero_nombre,
                   p.direccion AS parqueadero_direccion,
                   p.ciudad AS parqueadero_ciudad,
                   p.activo AS parqueadero_activo
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            WHERE e.usuario = ? AND e.contrasena = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario);
            stmt.setString(2, contrasena);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Empleado empleado = mapearEmpleado(rs);
                    // Si el parqueadero existe pero no tiene cantidad_cupos, establecer 0
                    if (empleado != null && empleado.getParqueadero() != null) {
                        empleado.getParqueadero().setCantidadCupos(0);
                    }
                    return empleado;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Empleado> obtenerTodos() {
        List<Empleado> lista = new ArrayList<>();

        String sql = """
            SELECT e.id, e.nombre, e.usuario, e.contrasena,
                   r.id AS rol_id, r.nombre AS rol_nombre,
                   e.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            ORDER BY e.nombre
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearEmpleado(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    public Empleado obtenerPorId(int id) {
        String sql = """
            SELECT e.id, e.nombre, e.usuario, e.contrasena,
                   r.id AS rol_id, r.nombre AS rol_nombre,
                   e.parqueadero_id,
                   p.nombre AS parqueadero_nombre,
                   p.direccion AS parqueadero_direccion,
                   p.ciudad AS parqueadero_ciudad,
                   p.activo AS parqueadero_activo,
                   p.cantidad_cupos AS parqueadero_cantidad_cupos
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            WHERE e.id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearEmpleado(rs);
                }
            }
        } catch (SQLException e) {
            // Si falla porque no existe la columna cantidad_cupos, intentar sin ella
            if (e.getMessage() != null && e.getMessage().contains("cantidad_cupos")) {
                return obtenerPorIdSinCantidadCupos(id);
            }
            e.printStackTrace();
        }

        return null;
    }
    
    private Empleado obtenerPorIdSinCantidadCupos(int id) {
        String sql = """
            SELECT e.id, e.nombre, e.usuario, e.contrasena,
                   r.id AS rol_id, r.nombre AS rol_nombre,
                   e.parqueadero_id,
                   p.nombre AS parqueadero_nombre,
                   p.direccion AS parqueadero_direccion,
                   p.ciudad AS parqueadero_ciudad,
                   p.activo AS parqueadero_activo
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            WHERE e.id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Empleado empleado = mapearEmpleado(rs);
                    // Si el parqueadero existe pero no tiene cantidad_cupos, establecer 0
                    if (empleado != null && empleado.getParqueadero() != null) {
                        empleado.getParqueadero().setCantidadCupos(0);
                    }
                    return empleado;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    public boolean crear(Empleado empleado) {
        String sql = """
            INSERT INTO empleados (nombre, usuario, contrasena, rol_id, parqueadero_id)
            VALUES (?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, empleado.getNombre());
            stmt.setString(2, empleado.getUsuario());
            stmt.setString(3, empleado.getContrasena());
            stmt.setInt(4, empleado.getRol().getId());

            if (empleado.getParqueadero() != null) {
                stmt.setInt(5, empleado.getParqueadero().getId());
            } else {
                stmt.setNull(5, Types.INTEGER);
            }

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        empleado.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public boolean actualizar(Empleado empleado) {
        String sql = """
            UPDATE empleados
            SET nombre = ?, usuario = ?, contrasena = ?, rol_id = ?, parqueadero_id = ?
            WHERE id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, empleado.getNombre());
            stmt.setString(2, empleado.getUsuario());
            stmt.setString(3, empleado.getContrasena());
            stmt.setInt(4, empleado.getRol().getId());

            if (empleado.getParqueadero() != null) {
                stmt.setInt(5, empleado.getParqueadero().getId());
            } else {
                stmt.setNull(5, Types.INTEGER);
            }

            stmt.setInt(6, empleado.getId());

            int filas = stmt.executeUpdate();
            return filas > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM empleados WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            int filas = stmt.executeUpdate();
            return filas > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    public boolean existeUsuario(String usuario) {
        String sql = "SELECT COUNT(*) FROM empleados WHERE usuario = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario);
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
}
