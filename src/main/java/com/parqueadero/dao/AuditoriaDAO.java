package com.parqueadero.dao;

import com.parqueadero.model.Auditoria;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuditoriaDAO {

    private Auditoria mapear(ResultSet rs) throws SQLException {
        Auditoria a = new Auditoria();
        a.setId(rs.getInt("id"));
        a.setEmpleadoId(rs.getInt("empleado_id"));
        a.setEmpleadoNombre(rs.getString("empleado_nombre"));
        a.setEmpleadoUsuario(rs.getString("empleado_usuario"));
        a.setRol(rs.getString("rol"));
        a.setTipoEvento(rs.getString("tipo_evento"));
        a.setCategoria(rs.getString("categoria"));
        a.setAccion(rs.getString("accion"));
        a.setDescripcion(rs.getString("descripcion"));
        a.setEntidadTipo(rs.getString("entidad_tipo"));
        
        Integer entidadId = rs.getObject("entidad_id", Integer.class);
        a.setEntidadId(entidadId);
        
        a.setDatosAnteriores(rs.getString("datos_anteriores"));
        a.setDatosNuevos(rs.getString("datos_nuevos"));
        a.setIpAddress(rs.getString("ip_address"));
        
        Timestamp ts = rs.getTimestamp("fecha_registro");
        if (ts != null) {
            a.setFechaRegistro(ts.toLocalDateTime());
        }
        
        Integer parqueaderoId = rs.getObject("parqueadero_id", Integer.class);
        a.setParqueaderoId(parqueaderoId);
        
        return a;
    }

    public void registrar(Auditoria auditoria) {
        String sql = """
            INSERT INTO auditoria 
            (empleado_id, empleado_nombre, empleado_usuario, rol, tipo_evento, categoria, 
             accion, descripcion, entidad_tipo, entidad_id, datos_anteriores, datos_nuevos, 
             ip_address, parqueadero_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, auditoria.getEmpleadoId());
            stmt.setString(2, auditoria.getEmpleadoNombre());
            stmt.setString(3, auditoria.getEmpleadoUsuario());
            stmt.setString(4, auditoria.getRol());
            stmt.setString(5, auditoria.getTipoEvento());
            stmt.setString(6, auditoria.getCategoria());
            stmt.setString(7, auditoria.getAccion());
            stmt.setString(8, auditoria.getDescripcion());
            stmt.setString(9, auditoria.getEntidadTipo());
            
            if (auditoria.getEntidadId() != null) {
                stmt.setInt(10, auditoria.getEntidadId());
            } else {
                stmt.setNull(10, Types.INTEGER);
            }
            
            stmt.setString(11, auditoria.getDatosAnteriores());
            stmt.setString(12, auditoria.getDatosNuevos());
            stmt.setString(13, auditoria.getIpAddress());
            
            if (auditoria.getParqueaderoId() != null) {
                stmt.setInt(14, auditoria.getParqueaderoId());
            } else {
                stmt.setNull(14, Types.INTEGER);
            }

            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Auditoria> buscar(LocalDateTime fechaInicio, LocalDateTime fechaFin, 
                                  String rol, String tipoEvento, String categoria,
                                  Integer empleadoId, String busquedaTexto, 
                                  Integer parqueaderoId, int offset, int limit) {
        List<Auditoria> resultados = new ArrayList<>();
        
        StringBuilder sql = new StringBuilder("""
            SELECT id, empleado_id, empleado_nombre, empleado_usuario, rol, tipo_evento, 
                   categoria, accion, descripcion, entidad_tipo, entidad_id, datos_anteriores, 
                   datos_nuevos, ip_address, fecha_registro, parqueadero_id
            FROM auditoria
            WHERE 1=1
        """);
        
        List<Object> params = new ArrayList<>();

        if (fechaInicio != null) {
            sql.append(" AND fecha_registro >= ?");
            params.add(Timestamp.valueOf(fechaInicio));
        }
        
        if (fechaFin != null) {
            sql.append(" AND fecha_registro <= ?");
            params.add(Timestamp.valueOf(fechaFin));
        }

        if (rol != null && !rol.isEmpty()) {
            sql.append(" AND rol = ?");
            params.add(rol);
        }
        
        if (tipoEvento != null && !tipoEvento.isEmpty()) {
            sql.append(" AND tipo_evento = ?");
            params.add(tipoEvento);
        }
        
        if (categoria != null && !categoria.isEmpty()) {
            sql.append(" AND categoria = ?");
            params.add(categoria);
        }
        
        if (empleadoId != null) {
            sql.append(" AND empleado_id = ?");
            params.add(empleadoId);
        }
        
        if (busquedaTexto != null && !busquedaTexto.trim().isEmpty()) {
            sql.append(" AND (descripcion LIKE ? OR accion LIKE ? OR empleado_nombre LIKE ? OR empleado_usuario LIKE ?)");
            String busqueda = "%" + busquedaTexto.trim() + "%";
            params.add(busqueda);
            params.add(busqueda);
            params.add(busqueda);
            params.add(busqueda);
        }
        
        if (parqueaderoId != null) {
            sql.append(" AND parqueadero_id = ?");
            params.add(parqueaderoId);
        }
        
        sql.append(" ORDER BY fecha_registro DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                resultados.add(mapear(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return resultados;
    }

    public int contar(LocalDateTime fechaInicio, LocalDateTime fechaFin, 
                     String rol, String tipoEvento, String categoria,
                     Integer empleadoId, String busquedaTexto, 
                     Integer parqueaderoId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM auditoria WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (fechaInicio != null) {
            sql.append(" AND fecha_registro >= ?");
            params.add(Timestamp.valueOf(fechaInicio));
        }
        
        if (fechaFin != null) {
            sql.append(" AND fecha_registro <= ?");
            params.add(Timestamp.valueOf(fechaFin));
        }

        if (rol != null && !rol.isEmpty()) {
            sql.append(" AND rol = ?");
            params.add(rol);
        }
        
        if (tipoEvento != null && !tipoEvento.isEmpty()) {
            sql.append(" AND tipo_evento = ?");
            params.add(tipoEvento);
        }
        
        if (categoria != null && !categoria.isEmpty()) {
            sql.append(" AND categoria = ?");
            params.add(categoria);
        }
        
        if (empleadoId != null) {
            sql.append(" AND empleado_id = ?");
            params.add(empleadoId);
        }
        
        if (busquedaTexto != null && !busquedaTexto.trim().isEmpty()) {
            sql.append(" AND (descripcion LIKE ? OR accion LIKE ? OR empleado_nombre LIKE ? OR empleado_usuario LIKE ?)");
            String busqueda = "%" + busquedaTexto.trim() + "%";
            params.add(busqueda);
            params.add(busqueda);
            params.add(busqueda);
            params.add(busqueda);
        }
        
        if (parqueaderoId != null) {
            sql.append(" AND parqueadero_id = ?");
            params.add(parqueaderoId);
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0;
    }

    public List<String> obtenerTiposEvento() {
        List<String> tipos = new ArrayList<>();
        String sql = "SELECT DISTINCT tipo_evento FROM auditoria ORDER BY tipo_evento";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                tipos.add(rs.getString("tipo_evento"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return tipos;
    }

    public List<String> obtenerCategorias() {
        List<String> categorias = new ArrayList<>();
        String sql = "SELECT DISTINCT categoria FROM auditoria ORDER BY categoria";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                categorias.add(rs.getString("categoria"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return categorias;
    }
}

