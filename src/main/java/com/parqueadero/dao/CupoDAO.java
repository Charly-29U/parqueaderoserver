package com.parqueadero.dao;

import com.parqueadero.model.Cupo;
import com.parqueadero.model.Parqueadero;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CupoDAO {

    public List<Cupo> obtenerTodos() {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Cupo cupo = mapearCupo(rs);
                cupos.add(cupo);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cupos;
    }

    private Cupo mapearCupo(ResultSet rs) throws SQLException {
        Cupo cupo = new Cupo();
        cupo.setId(rs.getInt("id"));
        cupo.setCodigo(rs.getString("codigo"));
        cupo.setDisponible(rs.getBoolean("disponible"));
        cupo.setEstado(Cupo.Estado.valueOf(rs.getString("estado")));

        // Mapear parqueadero
        int parqueaderoId = rs.getInt("parqueadero_id");
        if (!rs.wasNull()) {
            Parqueadero parqueadero = new Parqueadero();
            parqueadero.setId(parqueaderoId);
            try {
                parqueadero.setNombre(rs.getString("parqueadero_nombre"));
            } catch (SQLException ignored) {
                // Si no está en el SELECT, no pasa nada
            }
            cupo.setParqueadero(parqueadero);
        }

        return cupo;
    }

    public Cupo obtenerPorId(int id) {
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapearCupo(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Cupo obtenerPorCodigo(String codigo) {
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.codigo = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, codigo);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapearCupo(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Cupo> obtenerDisponibles() {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.disponible = TRUE AND c.estado = 'Libre'
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                cupos.add(mapearCupo(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cupos;
    }

    public List<Cupo> obtenerDisponiblesPorParqueadero(int parqueaderoId) {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.disponible = TRUE AND c.estado = 'Libre' AND c.parqueadero_id = ?
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, parqueaderoId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                cupos.add(mapearCupo(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cupos;
    }

    public boolean actualizar(Cupo cupo) {
        String sql = "UPDATE cupos SET disponible = ?, estado = ?, parqueadero_id = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBoolean(1, cupo.isDisponible());
            stmt.setString(2, cupo.getEstado().name());
            if (cupo.getParqueadero() != null) {
                stmt.setInt(3, cupo.getParqueadero().getId());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }
            stmt.setInt(4, cupo.getId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean crear(Cupo cupo) {
        String sql = "INSERT INTO cupos (codigo, disponible, estado, parqueadero_id) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, cupo.getCodigo());
            stmt.setBoolean(2, cupo.isDisponible());
            stmt.setString(3, cupo.getEstado().name());
            if (cupo.getParqueadero() != null) {
                stmt.setInt(4, cupo.getParqueadero().getId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        cupo.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean ocuparCupo(int cupoId) {
        String sql = "UPDATE cupos SET disponible = FALSE, estado = 'Ocupado' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cupoId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }


    public boolean reservarCupo(int cupoId) {
        String sql = "UPDATE cupos SET disponible = TRUE, estado = 'Reservado' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cupoId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean liberarCupo(int cupoId) {
        String sql = "UPDATE cupos SET disponible = TRUE, estado = 'Libre' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cupoId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean marcarMantenimiento(int cupoId) {
        String sql = "UPDATE cupos SET disponible = FALSE, estado = 'Mantenimiento' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cupoId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }


    public List<Cupo> obtenerPorParqueadero(int parqueaderoId) {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.parqueadero_id = ?
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, parqueaderoId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cupos.add(mapearCupo(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return cupos;
    }

    /**
     * Obtiene cupos disponibles y reservados (útil para renovaciones de mensualidades)
     */
    public List<Cupo> obtenerDisponiblesYReservados() {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.disponible = TRUE AND (c.estado = 'Libre' OR c.estado = 'Reservado')
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                cupos.add(mapearCupo(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cupos;
    }

    /**
     * Obtiene cupos disponibles y reservados por parqueadero
     */
    public List<Cupo> obtenerDisponiblesYReservadosPorParqueadero(int parqueaderoId) {
        List<Cupo> cupos = new ArrayList<>();
        String sql = """
            SELECT c.id, c.codigo, c.disponible, c.estado, c.parqueadero_id,
                   p.nombre AS parqueadero_nombre
            FROM cupos c
            LEFT JOIN parqueaderos p ON c.parqueadero_id = p.id
            WHERE c.disponible = TRUE AND (c.estado = 'Libre' OR c.estado = 'Reservado')
              AND c.parqueadero_id = ?
            ORDER BY c.codigo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, parqueaderoId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                cupos.add(mapearCupo(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cupos;
    }

    /**
     * Cuenta los cupos disponibles (Libre) por parqueadero
     * @param parqueaderoId ID del parqueadero
     * @return Cantidad de cupos disponibles
     */
    public int contarDisponiblesPorParqueadero(int parqueaderoId) {
        String sql = """
            SELECT COUNT(*) 
            FROM cupos 
            WHERE parqueadero_id = ? 
              AND disponible = TRUE 
              AND estado = 'Libre'
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, parqueaderoId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

}

