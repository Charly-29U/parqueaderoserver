package com.parqueadero.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/parqueadero"
                    + "?useSSL=false"
                    + "&allowPublicKeyRetrieval=true"
                    + "&serverTimezone=UTC";

    private static final String USER = System.getenv().getOrDefault("PARQUEADERO_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("PARQUEADERO_DB_PASSWORD", "");

    /**
     * Devuelve SIEMPRE una nueva conexión.
     *
     * Cada DAO ya usa try-with-resources (try(Connection conn = ...)), por lo que
     * la conexión se cierra automáticamente al finalizar el bloque.
     *
     * Esto evita compartir una única conexión estática entre varios hilos,
     * lo que estaba provocando errores como:
     *  - java.sql.SQLNonTransientConnectionException: No operations allowed after connection closed
     *  - java.sql.SQLException: No operations allowed after statement closed
     */
    public static Connection getConnection() {
        try {
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            //System.out.println("✅ Conexión a la BD establecida.");
            return conn;
        } catch (SQLException e) {
            System.out.println("❌ Error al conectar a la BD:");
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Método dejado por compatibilidad (por ejemplo, en TestDB).
     * Ya no mantiene una conexión estática, así que no hace nada.
     */
    public static void closeConnection() {
        // No-op: las conexiones se cierran en los DAOs mediante try-with-resources
    }
}
