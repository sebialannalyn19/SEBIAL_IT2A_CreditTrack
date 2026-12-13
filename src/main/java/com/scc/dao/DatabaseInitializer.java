package com.scc.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {

    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    public static void initialize() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            createPaymentsTable(conn);
            seedDefaultAdmin(conn);
            System.out.println("Database connection and admin verification initialized successfully.");
        } catch (SQLException e) {
            System.out.println("Database initialization failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void createPaymentsTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS Payments ("
                + "payment_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "sale_id INTEGER NOT NULL, "
                + "customer_id INTEGER NOT NULL, "
                + "user_id INTEGER NOT NULL, "
                + "amount REAL NOT NULL CHECK(amount > 0), "
                + "payment_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY(sale_id) REFERENCES Credit_Sales(sale_id), "
                + "FOREIGN KEY(customer_id) REFERENCES Customers(customer_id), "
                + "FOREIGN KEY(user_id) REFERENCES Users(user_id))";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static void seedDefaultAdmin(Connection conn) throws SQLException {
        String sql = "INSERT OR IGNORE INTO Users(username, password_hash, role, status) VALUES(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, DEFAULT_ADMIN_USERNAME);
            ps.setString(2, DEFAULT_ADMIN_PASSWORD);
            ps.setString(3, "Admin");
            ps.setString(4, "APPROVED");
            ps.executeUpdate();
        }
    }
}