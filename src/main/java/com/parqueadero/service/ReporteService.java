package com.parqueadero.service;

import com.parqueadero.dao.*;
import com.parqueadero.model.Mensualidad;
import com.parqueadero.model.Ticket;
import com.parqueadero.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Servicio de reportes con consultas agregadas en MySQL
 * Todas las agregaciones se realizan en la base de datos, no en Java
 */
public class ReporteService {
    private static ReporteService instancia;
    private TicketDAO ticketDAO;
    private MensualidadDAO mensualidadDAO;
    private CierreCajaDAO cierreCajaDAO;
    private EmpleadoDAO empleadoDAO;
    private CajaDAO cajaDAO;
    private CupoDAO cupoDAO;

    private ReporteService() {
        this.ticketDAO = new TicketDAO();
        this.mensualidadDAO = new MensualidadDAO();
        this.cierreCajaDAO = new CierreCajaDAO();
        this.empleadoDAO = new EmpleadoDAO();
        this.cajaDAO = new CajaDAO();
        this.cupoDAO = new CupoDAO();
    }

    public static ReporteService getInstancia() {
        if (instancia == null) {
            instancia = new ReporteService();
        }
        return instancia;
    }

    // ========== KPIs ==========

    public double obtenerIngresosTotales(LocalDateTime fechaInicio, LocalDateTime fechaFin) {

        String sql = """
        SELECT COALESCE(SUM(ingresos.valor_pagado), 0) AS total
        FROM (
            SELECT valor_pagado 
            FROM tickets 
            WHERE fecha_salida BETWEEN ? AND ? 
              AND estado = 'Cerrado'
            
            UNION ALL
            
            SELECT valor_pagado 
            FROM mensualidades 
            WHERE fecha_pago BETWEEN ? AND ? 
              AND activo = 1
        ) AS ingresos
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0.0;
    }

    public double obtenerIngresosTickets(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    public double obtenerIngresosMensualidades(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    public int obtenerCantidadTickets(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COUNT(*) as total
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ? AND estado = 'Cerrado'
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int obtenerCantidadMensualidades(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COUNT(*) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("total");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public double obtenerTicketPromedio(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COALESCE(AVG(valor_pagado), 0) as promedio
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado' AND valor_pagado > 0
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("promedio");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    public long obtenerTiempoPromedioMinutos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        String sql = """
            SELECT COALESCE(AVG(TIMESTAMPDIFF(MINUTE, fecha_entrada, fecha_salida)), 0) as promedio
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado' 
              AND fecha_entrada IS NOT NULL AND fecha_salida IS NOT NULL
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getLong("promedio");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public double obtenerOcupacionPromedio(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        // Calcular ocupación promedio basada en tickets activos por hora
        String sql = """
            SELECT 
                COALESCE(AVG(ocupacion_por_hora), 0) as promedio
            FROM (
                SELECT 
                    DATE_FORMAT(fecha_entrada, '%Y-%m-%d %H:00:00') as hora,
                    COUNT(*) * 100.0 / (SELECT COUNT(*) FROM cupos) as ocupacion_por_hora
                FROM tickets
                WHERE fecha_entrada BETWEEN ? AND ?
                  AND (fecha_salida IS NULL OR fecha_salida > fecha_entrada)
                GROUP BY DATE_FORMAT(fecha_entrada, '%Y-%m-%d %H:00:00')
            ) as ocupaciones
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("promedio");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    // ========== GRÁFICOS - Resumen Ejecutivo ==========

    /**
     * Evolución de ingresos diarios: Tickets, Mensualidades, Total
     */
    public Map<String, Map<String, Double>> obtenerIngresosDiarios(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Map<String, Double>> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                DATE(fecha_salida) as fecha,
                'Tickets' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY DATE(fecha_salida)
            UNION ALL
            SELECT 
                DATE(fecha_pago) as fecha,
                'Mensualidades' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
            GROUP BY DATE(fecha_pago)
            ORDER BY fecha, tipo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String fecha = rs.getDate("fecha").toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM"));
                String tipo = rs.getString("tipo");
                double total = rs.getDouble("total");

                datos.computeIfAbsent(fecha, k -> new HashMap<>()).put(tipo, total);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Distribución de ingresos: Tickets vs Mensualidades
     */
    public Map<String, Double> obtenerDistribucionIngresos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new HashMap<>();
        String sql = """
            SELECT 
                'Tickets' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            UNION ALL
            SELECT 
                'Mensualidades' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("tipo"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Ranking de fuentes de ingreso (horizontal)
     */
    public Map<String, Double> obtenerRankingIngresos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                'Tickets' as fuente,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            UNION ALL
            SELECT 
                'Mensualidades' as fuente,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
            ORDER BY total DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("fuente"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Comparativa de ingresos mensuales: Tickets y Mensualidades apilados
     */
    public Map<String, Map<String, Double>> obtenerIngresosMensuales(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Map<String, Double>> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                DATE_FORMAT(fecha_salida, '%Y-%m') as mes,
                'Tickets' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY DATE_FORMAT(fecha_salida, '%Y-%m')
            UNION ALL
            SELECT 
                DATE_FORMAT(fecha_pago, '%Y-%m') as mes,
                'Mensualidades' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
            GROUP BY DATE_FORMAT(fecha_pago, '%Y-%m')
            ORDER BY mes, tipo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String mes = rs.getString("mes");
                String tipo = rs.getString("tipo");
                double total = rs.getDouble("total");

                datos.computeIfAbsent(mes, k -> new HashMap<>()).put(tipo, total);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Heatmap de ocupación por hora y día (simulado)
     */
    public Map<String, Map<Integer, Double>> obtenerHeatmapOcupacion(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Map<Integer, Double>> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                DATE(fecha_entrada) as dia,
                HOUR(fecha_entrada) as hora,
                COUNT(*) * 100.0 / (SELECT COUNT(*) FROM cupos) as ocupacion
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ?
              AND (fecha_salida IS NULL OR fecha_salida > fecha_entrada)
            GROUP BY DATE(fecha_entrada), HOUR(fecha_entrada)
            ORDER BY dia, hora
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String dia = rs.getDate("dia").toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM"));
                int hora = rs.getInt("hora");
                double ocupacion = rs.getDouble("ocupacion");

                datos.computeIfAbsent(dia, k -> new HashMap<>()).put(hora, ocupacion);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Ocupación actual para gauge
     */
    public double obtenerOcupacionActual() {
        String sql = """
            SELECT COUNT(*) * 100.0 / (SELECT COUNT(*) FROM cupos) as ocupacion
            FROM tickets
            WHERE fecha_salida IS NULL AND estado = 'Abierto'
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble("ocupacion");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    /**
     * Resumen mensual con crecimiento
     */
    public List<Map<String, Object>> obtenerResumenMensual(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                DATE_FORMAT(fecha_salida, '%Y-%m') as mes,
                COALESCE(SUM(valor_pagado), 0) as ingresos_tickets
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY DATE_FORMAT(fecha_salida, '%Y-%m')
            ORDER BY mes
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            double anterior = 0.0;
            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                String mes = rs.getString("mes");
                double tickets = rs.getDouble("ingresos_tickets");

                // Obtener mensualidades para este mes
                String sqlMensualidades = """
                    SELECT COALESCE(SUM(valor_pagado), 0) as ingresos_mensualidades
                    FROM mensualidades
                    WHERE DATE_FORMAT(fecha_pago, '%Y-%m') = ? AND activo = 1
                """;
                double mensualidades = 0.0;
                try (PreparedStatement stmt2 = conn.prepareStatement(sqlMensualidades)) {
                    stmt2.setString(1, mes);
                    ResultSet rs2 = stmt2.executeQuery();
                    if (rs2.next()) {
                        mensualidades = rs2.getDouble("ingresos_mensualidades");
                    }
                }

                double total = tickets + mensualidades;
                double crecimiento = anterior > 0 ? ((total - anterior) / anterior) * 100 : 0.0;

                fila.put("mes", mes);
                fila.put("ingresos_tickets", tickets);
                fila.put("ingresos_mensualidades", mensualidades);
                fila.put("total", total);
                fila.put("crecimiento", crecimiento);

                datos.add(fila);
                anterior = total;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    // ========== GRÁFICOS - Ingresos y Ventas ==========

    /**
     * Ticket promedio por hora
     */
    public Map<Integer, Double> obtenerTicketPromedioPorHora(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<Integer, Double> datos = new HashMap<>();
        String sql = """
            SELECT 
                HOUR(fecha_salida) as hora,
                COALESCE(AVG(valor_pagado), 0) as promedio
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado' AND valor_pagado > 0
            GROUP BY HOUR(fecha_salida)
            ORDER BY hora
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getInt("hora"), rs.getDouble("promedio"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Pareto de ingresos por tipo de vehículo
     */
    public Map<String, Double> obtenerParetoTipoVehiculo(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                u.tipo_vehiculo,
                COALESCE(SUM(t.valor_pagado), 0) as total
            FROM tickets t
            LEFT JOIN usuarios u ON t.usuario_id = u.id
            WHERE t.fecha_salida BETWEEN ? AND ? AND t.estado = 'Cerrado'
            GROUP BY u.tipo_vehiculo
            ORDER BY total DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String tipo = rs.getString("tipo_vehiculo");
                if (tipo == null) tipo = "Ocasional";
                datos.put(tipo, rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Ingresos por tipo de cobro
     */
    public Map<String, Double> obtenerIngresosPorTipoCobro(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new HashMap<>();
        String sql = """
            SELECT 
                'Fracción' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado' AND usuario_id IS NULL
            UNION ALL
            SELECT 
                'Mensualidad' as tipo,
                COALESCE(SUM(valor_pagado), 0) as total
            FROM mensualidades
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("tipo"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Ingresos por caja/sucursal
     */
    public Map<String, Double> obtenerIngresosPorCaja(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                COALESCE(c.nombre, 'Sin Caja') as caja,
                COALESCE(SUM(t.valor_pagado), 0) as total
            FROM tickets t
            LEFT JOIN turnos tu ON t.turno_id = tu.id
            LEFT JOIN cajas c ON tu.caja_id = c.id
            WHERE t.fecha_salida BETWEEN ? AND ? AND t.estado = 'Cerrado'
            GROUP BY c.id, c.nombre
            ORDER BY total DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("caja"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    // ========== GRÁFICOS - Ocupación y Cupos ==========

    /**
     * Ocupación promedio por hora
     */
    public Map<Integer, Double> obtenerOcupacionPorHora(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<Integer, Double> datos = new HashMap<>();
        String sql = """
            SELECT 
                HOUR(fecha_entrada) as hora,
                COUNT(*) * 100.0 / (SELECT COUNT(*) FROM cupos) as ocupacion
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ?
              AND (fecha_salida IS NULL OR fecha_salida > fecha_entrada)
            GROUP BY HOUR(fecha_entrada)
            ORDER BY hora
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getInt("hora"), rs.getDouble("ocupacion"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Entradas y salidas por día
     */
    public Map<String, Map<String, Integer>> obtenerEntradasSalidas(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Map<String, Integer>> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                DATE(fecha_entrada) as dia,
                COUNT(*) as entradas
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ?
            GROUP BY DATE(fecha_entrada)
            UNION ALL
            SELECT 
                DATE(fecha_salida) as dia,
                COUNT(*) as salidas
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY DATE(fecha_salida)
        """;

        // Mejor consulta separada
        String sqlEntradas = """
            SELECT 
                DATE(fecha_entrada) as dia,
                COUNT(*) as cantidad
            FROM tickets
            WHERE fecha_entrada BETWEEN ? AND ?
            GROUP BY DATE(fecha_entrada)
        """;

        String sqlSalidas = """
            SELECT 
                DATE(fecha_salida) as dia,
                COUNT(*) as cantidad
            FROM tickets
            WHERE fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY DATE(fecha_salida)
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Entradas
            try (PreparedStatement stmt = conn.prepareStatement(sqlEntradas)) {
                stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
                stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    String dia = rs.getDate("dia").toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM"));
                    datos.computeIfAbsent(dia, k -> new HashMap<>()).put("Entradas", rs.getInt("cantidad"));
                }
            }

            // Salidas
            try (PreparedStatement stmt = conn.prepareStatement(sqlSalidas)) {
                stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
                stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    String dia = rs.getDate("dia").toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM"));
                    datos.computeIfAbsent(dia, k -> new HashMap<>()).put("Salidas", rs.getInt("cantidad"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Índice de rotación de cupos (vehículos por cupo por día)
     */
    public Map<String, Double> obtenerRotacionCupos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                c.codigo as cupo,
                COUNT(DISTINCT DATE(t.fecha_entrada)) as dias_uso,
                COUNT(t.id) as total_vehiculos,
                COUNT(t.id) / GREATEST(COUNT(DISTINCT DATE(t.fecha_entrada)), 1) as rotacion
            FROM cupos c
            LEFT JOIN tickets t ON c.id = t.cupo_id 
                AND t.fecha_entrada BETWEEN ? AND ?
            GROUP BY c.id, c.codigo
            ORDER BY rotacion DESC
            LIMIT 20
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("cupo"), rs.getDouble("rotacion"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Permanencia promedio por tipo de vehículo
     */
    public Map<String, Map<String, Long>> obtenerPermanenciaTipoVehiculo(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Map<String, Long>> datos = new HashMap<>();
        String sql = """
            SELECT 
                COALESCE(u.tipo_vehiculo, 'Ocasional') as tipo,
                MIN(TIMESTAMPDIFF(MINUTE, t.fecha_entrada, t.fecha_salida)) as minimo,
                AVG(TIMESTAMPDIFF(MINUTE, t.fecha_entrada, t.fecha_salida)) as promedio,
                MAX(TIMESTAMPDIFF(MINUTE, t.fecha_entrada, t.fecha_salida)) as maximo
            FROM tickets t
            LEFT JOIN usuarios u ON t.usuario_id = u.id
            WHERE t.fecha_salida BETWEEN ? AND ? AND t.estado = 'Cerrado'
              AND t.fecha_entrada IS NOT NULL AND t.fecha_salida IS NOT NULL
            GROUP BY u.tipo_vehiculo
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String tipo = rs.getString("tipo");
                Map<String, Long> valores = new HashMap<>();
                valores.put("minimo", rs.getLong("minimo"));
                valores.put("promedio", rs.getLong("promedio"));
                valores.put("maximo", rs.getLong("maximo"));
                datos.put(tipo, valores);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    // ========== GRÁFICOS - Operación y Cajas ==========

    /**
     * Ingresos por empleado
     */
    public Map<String, Double> obtenerIngresosPorEmpleado(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                e.nombre as empleado,
                COALESCE(SUM(t.valor_pagado), 0) as total
            FROM tickets t
            JOIN empleados e ON t.empleado_id = e.id
            WHERE t.fecha_salida BETWEEN ? AND ? AND t.estado = 'Cerrado'
            GROUP BY e.id, e.nombre
            ORDER BY total DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("empleado"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Flujo de caja por hora (acumulado)
     */
    public Map<Integer, Double> obtenerFlujoCajaPorHora(LocalDateTime fecha) {
        Map<Integer, Double> datos = new HashMap<>();
        String sql = """
            SELECT 
                HOUR(fecha_salida) as hora,
                COALESCE(SUM(valor_pagado), 0) as acumulado
            FROM tickets
            WHERE DATE(fecha_salida) = DATE(?) AND estado = 'Cerrado'
            GROUP BY HOUR(fecha_salida)
            ORDER BY hora
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fecha));

            ResultSet rs = stmt.executeQuery();
            double acumulado = 0.0;
            while (rs.next()) {
                acumulado += rs.getDouble("acumulado");
                datos.put(rs.getInt("hora"), acumulado);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Diferencias en cierres de caja
     */
    public Map<String, Double> obtenerDiferenciasCierres(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                CONCAT('Cierre ', cc.id) as cierre,
                cc.diferencia as diferencia
            FROM cierres_caja cc
            JOIN turnos t ON cc.turno_id = t.id
            WHERE cc.fecha_creacion BETWEEN ? AND ?
            ORDER BY cc.fecha_creacion DESC
            LIMIT 20
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                datos.put(rs.getString("cierre"), rs.getDouble("diferencia"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    // ========== GRÁFICOS - Clientes y Mensualidades ==========

    /**
     * Clientes ocasionales vs mensualistas
     */
    public Map<String, Integer> obtenerClientesOcasionalesMensualistas() {
        Map<String, Integer> datos = new HashMap<>();
        String sql = """
            SELECT 
                'Ocasionales' as tipo,
                COUNT(DISTINCT t.placa) as cantidad
            FROM tickets t
            WHERE t.usuario_id IS NULL
            UNION ALL
            SELECT 
                'Mensualistas' as tipo,
                COUNT(DISTINCT m.usuario_id) as cantidad
            FROM mensualidades m
            WHERE m.activo = 1
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                datos.put(rs.getString("tipo"), rs.getInt("cantidad"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Tasa de retención de mensualidades (mensual)
     */
    public Map<String, Double> obtenerTasaRetencion(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Map<String, Double> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                DATE_FORMAT(fecha_pago, '%Y-%m') as mes,
                COUNT(DISTINCT usuario_id) as activas,
                (SELECT COUNT(DISTINCT usuario_id) 
                 FROM mensualidades m2 
                 WHERE DATE_FORMAT(m2.fecha_pago, '%Y-%m') = DATE_FORMAT(m1.fecha_pago, '%Y-%m')
                   AND m2.activo = 1) as total
            FROM mensualidades m1
            WHERE fecha_pago BETWEEN ? AND ? AND activo = 1
            GROUP BY DATE_FORMAT(fecha_pago, '%Y-%m')
            ORDER BY mes
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                double retencion = rs.getInt("total") > 0
                        ? (rs.getInt("activas") * 100.0 / rs.getInt("total"))
                        : 0.0;
                datos.put(rs.getString("mes"), retencion);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Antigüedad de clientes mensualistas
     */
    public Map<String, Integer> obtenerAntiguedadClientes() {
        Map<String, Integer> datos = new LinkedHashMap<>();
        String sql = """
            SELECT 
                CASE 
                    WHEN TIMESTAMPDIFF(MONTH, MIN(fecha_inicio), CURDATE()) < 3 THEN '0-3 meses'
                    WHEN TIMESTAMPDIFF(MONTH, MIN(fecha_inicio), CURDATE()) < 6 THEN '3-6 meses'
                    WHEN TIMESTAMPDIFF(MONTH, MIN(fecha_inicio), CURDATE()) < 12 THEN '6-12 meses'
                    ELSE '1 año o más'
                END as rango,
                COUNT(DISTINCT usuario_id) as cantidad
            FROM mensualidades
            WHERE activo = 1 AND fecha_inicio IS NOT NULL
            GROUP BY rango
            ORDER BY 
                CASE rango
                    WHEN '0-3 meses' THEN 1
                    WHEN '3-6 meses' THEN 2
                    WHEN '6-12 meses' THEN 3
                    ELSE 4
                END
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                datos.put(rs.getString("rango"), rs.getInt("cantidad"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    // ========== MÉTODOS LEGACY (mantener compatibilidad) ==========

    public double obtenerIngresosPorFecha(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return obtenerIngresosTotales(fechaInicio, fechaFin);
    }

    public int obtenerCantidadTicketsPorFecha(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return obtenerCantidadTickets(fechaInicio, fechaFin);
    }


    public Map<Integer, Double> obtenerIngresosPorHora(LocalDateTime fecha) {
        Map<Integer, Double> datos = new HashMap<>();
        String sql = """
            SELECT HOUR(fecha_salida) as hora, SUM(valor_pagado) as total
            FROM tickets
            WHERE DATE(fecha_salida) = DATE(?) AND fecha_salida IS NOT NULL AND estado = 'Cerrado'
            GROUP BY HOUR(fecha_salida)
            ORDER BY hora
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fecha));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                datos.put(rs.getInt("hora"), rs.getDouble("total"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    public Map<String, Integer> obtenerTopPlacas(LocalDateTime fechaInicio, LocalDateTime fechaFin, int limite) {
        Map<String, Integer> placas = new HashMap<>();
        String sql = """
            SELECT placa, COUNT(*) as cantidad
            FROM tickets
            WHERE fecha_salida IS NOT NULL
              AND fecha_salida BETWEEN ? AND ? AND estado = 'Cerrado'
            GROUP BY placa
            ORDER BY cantidad DESC
            LIMIT ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setInt(3, limite);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                placas.put(rs.getString("placa"), rs.getInt("cantidad"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return placas;
    }

    // ========== NUEVOS MÉTODOS PARA REPORTES ADICIONALES ==========

    /**
     * Estadísticas de cupos: total, disponibles, ocupados, reservados, en mantenimiento
     */
    public Map<String, Integer> obtenerEstadisticasCupos() {
        Map<String, Integer> estadisticas = new HashMap<>();
        String sql = """
            SELECT 
                COUNT(*) as total,
                SUM(CASE WHEN estado = 'Libre' AND disponible = TRUE THEN 1 ELSE 0 END) as disponibles,
                SUM(CASE WHEN estado = 'Ocupado' THEN 1 ELSE 0 END) as ocupados,
                SUM(CASE WHEN estado = 'Reservado' THEN 1 ELSE 0 END) as reservados,
                SUM(CASE WHEN estado = 'Mantenimiento' THEN 1 ELSE 0 END) as mantenimiento
            FROM cupos
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                estadisticas.put("total", rs.getInt("total"));
                estadisticas.put("disponibles", rs.getInt("disponibles"));
                estadisticas.put("ocupados", rs.getInt("ocupados"));
                estadisticas.put("reservados", rs.getInt("reservados"));
                estadisticas.put("mantenimiento", rs.getInt("mantenimiento"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return estadisticas;
    }

    /**
     * Estadísticas de cupos por parqueadero
     */
    public List<Map<String, Object>> obtenerEstadisticasCuposPorParqueadero() {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                p.nombre as parqueadero,
                COUNT(c.id) as total_cupos,
                SUM(CASE WHEN c.estado = 'Libre' AND c.disponible = TRUE THEN 1 ELSE 0 END) as disponibles,
                SUM(CASE WHEN c.estado = 'Ocupado' THEN 1 ELSE 0 END) as ocupados,
                SUM(CASE WHEN c.estado = 'Reservado' THEN 1 ELSE 0 END) as reservados,
                SUM(CASE WHEN c.estado = 'Mantenimiento' THEN 1 ELSE 0 END) as mantenimiento,
                ROUND(SUM(CASE WHEN c.estado = 'Ocupado' THEN 1 ELSE 0 END) * 100.0 / COUNT(c.id), 2) as ocupacion_porcentaje
            FROM parqueaderos p
            LEFT JOIN cupos c ON p.id = c.parqueadero_id
            WHERE p.activo = 1
            GROUP BY p.id, p.nombre
            ORDER BY p.nombre
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("parqueadero", rs.getString("parqueadero"));
                fila.put("total_cupos", rs.getInt("total_cupos"));
                fila.put("disponibles", rs.getInt("disponibles"));
                fila.put("ocupados", rs.getInt("ocupados"));
                fila.put("reservados", rs.getInt("reservados"));
                fila.put("mantenimiento", rs.getInt("mantenimiento"));
                fila.put("ocupacion_porcentaje", rs.getDouble("ocupacion_porcentaje"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Estadísticas de empleados: cantidad de tickets procesados e ingresos generados
     */
    public List<Map<String, Object>> obtenerEstadisticasEmpleados(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                e.nombre as empleado,
                e.usuario,
                r.nombre as rol,
                COALESCE(p.nombre, 'Sin asignar') as parqueadero,
                COUNT(t.id) as tickets_procesados,
                COALESCE(SUM(t.valor_pagado), 0) as ingresos_generados,
                COALESCE(AVG(t.valor_pagado), 0) as ticket_promedio
            FROM empleados e
            JOIN roles r ON e.rol_id = r.id
            LEFT JOIN parqueaderos p ON e.parqueadero_id = p.id
            LEFT JOIN tickets t ON e.id = t.empleado_id 
                AND t.fecha_salida BETWEEN ? AND ? 
                AND t.estado = 'Cerrado'
            GROUP BY e.id, e.nombre, e.usuario, r.nombre, p.nombre
            ORDER BY ingresos_generados DESC, tickets_procesados DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("empleado", rs.getString("empleado"));
                fila.put("usuario", rs.getString("usuario"));
                fila.put("rol", rs.getString("rol"));
                fila.put("parqueadero", rs.getString("parqueadero"));
                fila.put("tickets_procesados", rs.getInt("tickets_procesados"));
                fila.put("ingresos_generados", rs.getDouble("ingresos_generados"));
                fila.put("ticket_promedio", rs.getDouble("ticket_promedio"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Estadísticas de parqueaderos: ingresos, tickets, mensualidades
     */
    public List<Map<String, Object>> obtenerEstadisticasParqueaderos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                p.nombre as parqueadero,
                p.ciudad,
                COUNT(DISTINCT t.id) as tickets,
                COUNT(DISTINCT m.id) as mensualidades,
                COALESCE(SUM(t.valor_pagado), 0) as ingresos_tickets,
                COALESCE(SUM(m.valor_pagado), 0) as ingresos_mensualidades,
                COALESCE(SUM(t.valor_pagado), 0) + COALESCE(SUM(m.valor_pagado), 0) as ingresos_totales
            FROM parqueaderos p
            LEFT JOIN tickets t ON p.id = t.parqueadero_id 
                AND t.fecha_salida BETWEEN ? AND ? 
                AND t.estado = 'Cerrado'
            LEFT JOIN mensualidades m ON p.id = m.parqueadero_id 
                AND m.fecha_pago BETWEEN ? AND ? 
                AND m.activo = 1
            WHERE p.activo = 1
            GROUP BY p.id, p.nombre, p.ciudad
            ORDER BY ingresos_totales DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setTimestamp(3, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(4, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("parqueadero", rs.getString("parqueadero"));
                fila.put("ciudad", rs.getString("ciudad"));
                fila.put("tickets", rs.getInt("tickets"));
                fila.put("mensualidades", rs.getInt("mensualidades"));
                fila.put("ingresos_tickets", rs.getDouble("ingresos_tickets"));
                fila.put("ingresos_mensualidades", rs.getDouble("ingresos_mensualidades"));
                fila.put("ingresos_totales", rs.getDouble("ingresos_totales"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Top 10 placas más frecuentes
     */
    public List<Map<String, Object>> obtenerTopPlacasFrecuentes(LocalDateTime fechaInicio, LocalDateTime fechaFin, int limite) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                t.placa,
                u.nombre as nombre_usuario,
                u.tipo_vehiculo,
                COUNT(*) as cantidad_visitas,
                COALESCE(SUM(t.valor_pagado), 0) as total_gastado,
                COALESCE(AVG(t.valor_pagado), 0) as promedio_por_visita
            FROM tickets t
            LEFT JOIN usuarios u ON t.placa = u.placa
            WHERE t.fecha_entrada BETWEEN ? AND ?
            GROUP BY t.placa, u.nombre, u.tipo_vehiculo
            ORDER BY cantidad_visitas DESC
            LIMIT ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            stmt.setInt(3, limite);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("placa", rs.getString("placa"));
                fila.put("nombre_usuario", rs.getString("nombre_usuario") != null ? rs.getString("nombre_usuario") : "Ocasional");
                fila.put("tipo_vehiculo", rs.getString("tipo_vehiculo") != null ? rs.getString("tipo_vehiculo") : "N/A");
                fila.put("cantidad_visitas", rs.getInt("cantidad_visitas"));
                fila.put("total_gastado", rs.getDouble("total_gastado"));
                fila.put("promedio_por_visita", rs.getDouble("promedio_por_visita"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Estadísticas de turnos y cajas
     */
    public List<Map<String, Object>> obtenerEstadisticasTurnos(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                c.nombre as caja,
                COUNT(DISTINCT t.id) as turnos_abiertos,
                COUNT(DISTINCT CASE WHEN t.estado = 'Cerrado' THEN t.id END) as turnos_cerrados,
                COALESCE(SUM(cc.monto_final - cc.monto_inicial), 0) as ingresos_turnos,
                COALESCE(AVG(cc.diferencia), 0) as diferencia_promedio
            FROM cajas c
            LEFT JOIN turnos t ON c.id = t.caja_id 
                AND t.fecha_inicio BETWEEN ? AND ?
            LEFT JOIN cierres_caja cc ON t.id = cc.turno_id
            WHERE c.activa = 1
            GROUP BY c.id, c.nombre
            ORDER BY ingresos_turnos DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("caja", rs.getString("caja"));
                fila.put("turnos_abiertos", rs.getInt("turnos_abiertos"));
                fila.put("turnos_cerrados", rs.getInt("turnos_cerrados"));
                fila.put("ingresos_turnos", rs.getDouble("ingresos_turnos"));
                fila.put("diferencia_promedio", rs.getDouble("diferencia_promedio"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }

    /**
     * Distribución de ingresos por tipo de vehículo
     */
    public List<Map<String, Object>> obtenerDistribucionPorTipoVehiculo(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        List<Map<String, Object>> datos = new ArrayList<>();
        String sql = """
            SELECT 
                COALESCE(u.tipo_vehiculo, 'Ocasional') as tipo_vehiculo,
                COUNT(t.id) as cantidad_tickets,
                COALESCE(SUM(t.valor_pagado), 0) as ingresos,
                COALESCE(AVG(t.valor_pagado), 0) as promedio_ticket,
                COALESCE(AVG(TIMESTAMPDIFF(MINUTE, t.fecha_entrada, t.fecha_salida)), 0) as tiempo_promedio_minutos
            FROM tickets t
            LEFT JOIN usuarios u ON t.usuario_id = u.id
            WHERE t.fecha_salida BETWEEN ? AND ? AND t.estado = 'Cerrado'
            GROUP BY u.tipo_vehiculo
            ORDER BY ingresos DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(fechaInicio));
            stmt.setTimestamp(2, Timestamp.valueOf(fechaFin));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("tipo_vehiculo", rs.getString("tipo_vehiculo"));
                fila.put("cantidad_tickets", rs.getInt("cantidad_tickets"));
                fila.put("ingresos", rs.getDouble("ingresos"));
                fila.put("promedio_ticket", rs.getDouble("promedio_ticket"));
                fila.put("tiempo_promedio_minutos", rs.getLong("tiempo_promedio_minutos"));
                datos.add(fila);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }
}