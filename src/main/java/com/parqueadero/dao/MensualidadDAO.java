package com.parqueadero.dao;

import com.parqueadero.model.Mensualidad;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MensualidadDAO {

    private Mensualidad mapear(ResultSet rs) throws SQLException {
        Mensualidad m = new Mensualidad();
        m.setId(rs.getInt("id"));
        m.setUsuarioId(rs.getInt("usuario_id"));
        // Manejar cupo_id como Integer (puede ser null en teoría)
        Integer cupoId = rs.getObject("cupo_id", Integer.class);
        m.setCupoId(cupoId);

        Date fInicio = rs.getDate("fecha_inicio");
        if (fInicio != null) {
            m.setFechaInicio(fInicio.toLocalDate());
        }

        Date fFin = rs.getDate("fecha_fin");
        if (fFin != null) {
            m.setFechaFin(fFin.toLocalDate());
        }

        m.setActivo(rs.getBoolean("activo"));
        m.setValorPagado(rs.getDouble("valor_pagado"));

        Timestamp tsPago = rs.getTimestamp("fecha_pago");
        if (tsPago != null) {
            m.setFechaPago(tsPago.toLocalDateTime());
        }

        // Mapear turno_id
        try {
            int turnoId = rs.getInt("turno_id");
            if (!rs.wasNull()) {
                m.setTurnoId(turnoId);
            }
        } catch (SQLException ignored) {}

        // Mapear parqueadero_id
        try {
            int parqueaderoId = rs.getInt("parqueadero_id");
            if (!rs.wasNull()) {
                m.setParqueaderoId(parqueaderoId);
            }
        } catch (SQLException ignored) {}

        return m;
    }

    public List<Mensualidad> listarTodos() {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    ORDER BY id DESC
                """;

        List<Mensualidad> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapear(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    public List<Mensualidad> listarPorParqueadero(Integer parqueaderoId) {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    WHERE (? IS NULL OR parqueadero_id = ?)
                    ORDER BY id DESC
                """;

        List<Mensualidad> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (parqueaderoId != null) {
                stmt.setInt(1, parqueaderoId);
                stmt.setInt(2, parqueaderoId);
            } else {
                stmt.setNull(1, Types.INTEGER);
                stmt.setNull(2, Types.INTEGER);
            }

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                lista.add(mapear(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }


    public Mensualidad obtenerActivaPorUsuario(int usuarioId) {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    WHERE usuario_id = ?
                      AND activo = 1
                      AND (fecha_inicio IS NULL OR fecha_inicio <= CURDATE())
                      AND (fecha_fin IS NULL OR fecha_fin >= CURDATE())
                    ORDER BY fecha_inicio DESC
                    LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, usuarioId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapear(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Mensualidad obtenerActivaPorCupo(int cupoId) {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    WHERE cupo_id = ?
                      AND activo = 1
                      AND (fecha_inicio IS NULL OR fecha_inicio <= CURDATE())
                      AND (fecha_fin IS NULL OR fecha_fin >= CURDATE())
                    ORDER BY fecha_inicio DESC
                    LIMIT 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cupoId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapear(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean crear(Mensualidad mensualidad) {
        String sql = """
                INSERT INTO mensualidades 
                (usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, mensualidad.getUsuarioId());
            if (mensualidad.getCupoId() != null) {
                stmt.setInt(2, mensualidad.getCupoId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }

            LocalDate fi = mensualidad.getFechaInicio();
            LocalDate ff = mensualidad.getFechaFin();

            if (fi != null) stmt.setDate(3, Date.valueOf(fi));
            else stmt.setNull(3, Types.DATE);

            if (ff != null) stmt.setDate(4, Date.valueOf(ff));
            else stmt.setNull(4, Types.DATE);

            stmt.setBoolean(5, mensualidad.isActivo());
            stmt.setDouble(6, mensualidad.getValorPagado());
            stmt.setTimestamp(7, Timestamp.valueOf(mensualidad.getFechaPago()));

            if (mensualidad.getTurnoId() != null) {
                stmt.setInt(8, mensualidad.getTurnoId());
            } else {
                stmt.setNull(8, Types.INTEGER);
            }

            if (mensualidad.getParqueaderoId() != null) {
                stmt.setInt(9, mensualidad.getParqueaderoId());
            } else {
                stmt.setNull(9, Types.INTEGER);
            }

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    mensualidad.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean actualizar(Mensualidad mensualidad) {
        String sql = """
            UPDATE mensualidades
            SET usuario_id = ?, cupo_id = ?, fecha_inicio = ?, fecha_fin = ?, activo = ?, valor_pagado = ?, fecha_pago = ?
            WHERE id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, mensualidad.getUsuarioId());
            if (mensualidad.getCupoId() != null) {
                stmt.setInt(2, mensualidad.getCupoId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }

            LocalDate fi = mensualidad.getFechaInicio();
            LocalDate ff = mensualidad.getFechaFin();

            if (fi != null) stmt.setDate(3, Date.valueOf(fi));
            else stmt.setNull(3, Types.DATE);

            if (ff != null) stmt.setDate(4, Date.valueOf(ff));
            else stmt.setNull(4, Types.DATE);

            stmt.setBoolean(5, mensualidad.isActivo());
            stmt.setDouble(6, mensualidad.getValorPagado());

            if (mensualidad.getFechaPago() != null)
                stmt.setTimestamp(7, Timestamp.valueOf(mensualidad.getFechaPago()));
            else
                stmt.setNull(7, Types.TIMESTAMP);

            stmt.setInt(8, mensualidad.getId());

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean desactivar(int id) {
        String sql = "UPDATE mensualidades SET activo = 0 WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Obtiene todas las mensualidades que están vencidas (fecha_fin < CURDATE() y activo = 1)
     */
    public List<Mensualidad> obtenerVencidas() {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    WHERE activo = 1
                      AND fecha_fin IS NOT NULL
                      AND fecha_fin < CURDATE()
                    ORDER BY fecha_fin DESC
                """;

        List<Mensualidad> lista = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapear(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }

    /**
     * Desactiva todas las mensualidades vencidas y retorna la cantidad desactivada
     */
    public int desactivarVencidas() {
        String sql = """
                    UPDATE mensualidades
                    SET activo = 0
                    WHERE activo = 1
                      AND fecha_fin IS NOT NULL
                      AND fecha_fin < CURDATE()
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            return stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Obtiene una mensualidad por su ID
     */
    public Mensualidad obtenerPorId(int id) {
        String sql = """
                    SELECT id, usuario_id, cupo_id, fecha_inicio, fecha_fin, activo, valor_pagado, fecha_pago, turno_id, parqueadero_id
                    FROM mensualidades
                    WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapear(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
