package com.parqueadero.util;

import com.parqueadero.util.DatabaseConnection;
import java.sql.Connection;

public class TestDB {
    public static void main(String[] args) {
        Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            System.out.println("🎉 Conexión exitosa a MySQL!");
        } else {
            System.out.println("🚫 No se pudo conectar a MySQL.");
        }
        DatabaseConnection.closeConnection();
    }
}
