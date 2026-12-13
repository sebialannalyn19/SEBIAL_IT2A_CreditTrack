package com.scc.dao;

import com.scc.model.Customer;
import com.scc.model.Payment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDao {
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final CustomerDao customerDao = new CustomerDao();

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** Records a payment against one sale. Everything runs in a single transaction. */
    public void addPayment(int saleId, int cashierUserId, double amount) throws SQLException {
        int customerId = 0;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                double saleAmount;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT customer_id, amount FROM Credit_Sales WHERE sale_id = ?")) {
                    ps.setInt(1, saleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Sale ID " + saleId + " not found.");
                        }
                        customerId = rs.getInt("customer_id");
                        saleAmount = rs.getDouble("amount");
                    }
                }

                double alreadyPaid = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COALESCE(SUM(amount), 0) FROM Payments WHERE sale_id = ?")) {
                    ps.setInt(1, saleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            alreadyPaid = rs.getDouble(1);
                        }
                    }
                }

                double balance = round2(saleAmount - alreadyPaid);
                if (balance <= 0) {
                    throw new SQLException("This sale is already fully paid.");
                }
                if (amount > balance + 0.005) {
                    throw new SQLException("Payment exceeds the remaining balance of ₱" + String.format("%.2f", balance) + ".");
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO Payments (sale_id, customer_id, user_id, amount) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, saleId);
                    ps.setInt(2, customerId);
                    ps.setInt(3, cashierUserId);
                    ps.setDouble(4, amount);
                    ps.executeUpdate();
                }

                if (round2(saleAmount - (alreadyPaid + amount)) <= 0) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE Credit_Sales SET status = 'PAID' WHERE sale_id = ?")) {
                        ps.setInt(1, saleId);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }

        // Log AFTER the connection is closed (avoids SQLite "database is locked")
        Customer cust = customerDao.getCustomerById(customerId);
        String name = (cust != null) ? cust.fullName() : ("ID #" + customerId);
        activityLogDao.logAction(cashierUserId, "Recorded payment of ₱" + String.format("%.2f", amount)
                + " for Sale #" + saleId + " (Customer " + name + ")");
    }

    public double getTotalCredit(int customerId) throws SQLException {
        return sum("SELECT COALESCE(SUM(amount), 0) FROM Credit_Sales WHERE customer_id = ?", customerId);
    }

    public double getTotalPaid(int customerId) throws SQLException {
        return sum("SELECT COALESCE(SUM(amount), 0) FROM Payments WHERE customer_id = ?", customerId);
    }

    public double getOutstandingBalance(int customerId) throws SQLException {
        return round2(getTotalCredit(customerId) - getTotalPaid(customerId));
    }

    public List<Payment> getPaymentsByCustomerId(int customerId) throws SQLException {
        String sql = "SELECT payment_id, sale_id, customer_id, user_id, amount, payment_date "
                + "FROM Payments WHERE customer_id = ? ORDER BY payment_id DESC";
        List<Payment> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Payment(
                            rs.getInt("payment_id"),
                            rs.getInt("sale_id"),
                            rs.getInt("customer_id"),
                            rs.getInt("user_id"),
                            rs.getDouble("amount"),
                            rs.getString("payment_date")
                    ));
                }
            }
        }
        return list;
    }

    private double sum(String sql, int customerId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }
}