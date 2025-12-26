package com.pos.dao;

import com.pos.config.DatabaseConnect;
import java.sql.*;

public class SettlementDAO {

    // 1. HITUNG TOTAL UANG TUNAI HARI INI (PER KASIR)
    public double getTodayCashSystem(int userId) {
        double total = 0;
        // Hanya hitung status 'paid' dan metode 'TUNAI'
        String sql = "SELECT SUM(total_amount) AS omset " +
                     "FROM orders " +
                     "WHERE user_id = ? " +
                     "AND status = 'paid' " +
                     "AND payment_method = 'TUNAI' " +
                     "AND DATE(order_date) = CURDATE()"; 

        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                total = rs.getDouble("omset");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return total;
    }

    // 2. SIMPAN REKAP SHIFT
    public boolean saveSettlement(int userId, double systemTotal, double actualTotal) {
        String sql = "INSERT INTO settlements (user_id, total_system, total_actual, difference) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            double diff = actualTotal - systemTotal;
            
            stmt.setInt(1, userId);
            stmt.setDouble(2, systemTotal);
            stmt.setDouble(3, actualTotal);
            stmt.setDouble(4, diff);
            
            stmt.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}