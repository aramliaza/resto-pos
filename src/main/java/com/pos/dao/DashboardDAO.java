package com.pos.dao;

import com.pos.config.DatabaseConnect;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardDAO {

    // 1. Total Pendapatan Hari Ini
    public double getTodayRevenue() {
        String sql = "SELECT SUM(total_amount) FROM orders WHERE DATE(order_date) = CURDATE() AND status = 'paid'";
        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 2. Total Transaksi Hari Ini
    public int getTodayTransactionCount() {
        String sql = "SELECT COUNT(*) FROM orders WHERE DATE(order_date) = CURDATE() AND status = 'paid'";
        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 3. Jumlah Produk Stok Menipis (< 10)
    public int getLowStockCount() {
        String sql = "SELECT COUNT(*) FROM products WHERE stock < 10 AND is_active = 1";
        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 4. Top 5 Produk Terlaris (Untuk Grafik/Tabel)
    public List<Map<String, Object>> getTopProducts() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT p.name, SUM(d.quantity) as total_qty " +
                     "FROM order_details d " +
                     "JOIN products p ON d.product_id = p.product_id " +
                     "JOIN orders o ON d.order_id = o.order_id " +
                     "WHERE o.status = 'paid' " +
                     "GROUP BY d.product_id " +
                     "ORDER BY total_qty DESC " +
                     "LIMIT 5";

        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("name", rs.getString("name"));
                row.put("qty", rs.getInt("total_qty"));
                list.add(row);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}