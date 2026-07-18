package com.bms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DatabaseManager — Singleton JDBC connection manager.
 * 
 * Provides connections with manual transaction control (autoCommit=false)
 * to support ACID-compliant banking operations.
 * 
 * Configuration:
 *   Update the URL, USER, and PASSWORD constants to match your MySQL setup.
 */
public class DatabaseManager {

    // === Database Configuration ===
    private static final String URL  = "jdbc:mysql://localhost:3306/bms_db?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = "";  // Update with your MySQL password

    // Singleton instance
    private static DatabaseManager instance;

    // === Constructor (private for singleton) ===
    private DatabaseManager() {
        try {
            // Load MySQL JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("[DB] MySQL JDBC driver loaded successfully.");
        } catch (ClassNotFoundException e) {
            System.err.println("[DB] ERROR: MySQL JDBC driver not found!");
            System.err.println("[DB] Ensure mysql-connector-j-8.x.jar is in the classpath.");
            throw new RuntimeException("MySQL JDBC driver not found", e);
        }
    }

    /**
     * Get the singleton instance of DatabaseManager.
     */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /**
     * Get a new database connection with autoCommit DISABLED.
     * Caller is responsible for committing/rolling back and closing.
     *
     * @return A Connection object with autoCommit=false
     * @throws SQLException if connection fails
     */
    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL, USER, PASS);
        conn.setAutoCommit(false); // Manual transaction control
        return conn;
    }

    /**
     * Commit the current transaction.
     */
    public static void commitTransaction(Connection conn) {
        if (conn != null) {
            try {
                conn.commit();
            } catch (SQLException e) {
                System.err.println("[DB] Commit failed: " + e.getMessage());
            }
        }
    }

    /**
     * Rollback the current transaction.
     */
    public static void rollbackTransaction(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException e) {
                System.err.println("[DB] Rollback failed: " + e.getMessage());
            }
        }
    }

    /**
     * Safely close a connection, returning it to the pool.
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("[DB] Close failed: " + e.getMessage());
            }
        }
    }
}
