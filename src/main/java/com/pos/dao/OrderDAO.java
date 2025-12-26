package com.pos.dao;

import com.pos.config.DatabaseConnect;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrderDAO {

    // --- 1. SIMPAN TRANSAKSI ---

    // Update parameter method
    public boolean saveTransaction(int userId, Map<Integer, Integer> cartMap, double totalAmount, 
                                   String orderType, String tableInfo, String paymentMethod) { // <--- PARAMETER BARU
        
        Connection conn = null;
        PreparedStatement stmtOrder = null;
        PreparedStatement stmtDetail = null;
        PreparedStatement stmtStock = null;
        ResultSet rs = null;

        // SQL UPDATE: Masukkan kolom baru
        String sqlOrder = "INSERT INTO orders (user_id, total_amount, status, order_type, table_number, payment_method) VALUES (?, ?, 'paid', ?, ?, ?)";
        String sqlDetail = "INSERT INTO order_details (order_id, product_id, quantity, price_at_moment, subtotal) VALUES (?, ?, ?, ?, ?)";
        String sqlStock = "UPDATE products SET stock = stock - ? WHERE product_id = ?";
        String sqlGetPrice = "SELECT price FROM products WHERE product_id = ?";

        try {
            conn = DatabaseConnect.getConnection();
            conn.setAutoCommit(false); 

            // 1. Header Order
            stmtOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS);
            stmtOrder.setInt(1, userId);
            stmtOrder.setDouble(2, totalAmount);
            stmtOrder.setString(3, orderType);      // Baru
            stmtOrder.setString(4, tableInfo);      // Baru
            stmtOrder.setString(5, paymentMethod);  // Baru
            stmtOrder.executeUpdate();

            rs = stmtOrder.getGeneratedKeys();
            int orderId = 0;
            if (rs.next()) orderId = rs.getInt(1);

            // ... (SISA KODE KE BAWAH SAMA PERSIS SEPERTI SEBELUMNYA: Insert Detail & Update Stock) ...
            
            // Biar hemat tempat, copy paste saja bagian LOOPING DETAIL & STOK dari kode OrderDAO sebelumnya.
            // Tidak ada perubahan di bagian looping detail.
            
            stmtDetail = conn.prepareStatement(sqlDetail);
            stmtStock = conn.prepareStatement(sqlStock);
            PreparedStatement stmtPrice = conn.prepareStatement(sqlGetPrice);

            for (Map.Entry<Integer, Integer> entry : cartMap.entrySet()) {
                int productId = entry.getKey();
                int qty = entry.getValue();

                stmtPrice.setInt(1, productId);
                ResultSet rsPrice = stmtPrice.executeQuery();
                double currentPrice = 0;
                if(rsPrice.next()) currentPrice = rsPrice.getDouble("price");

                stmtDetail.setInt(1, orderId);
                stmtDetail.setInt(2, productId);
                stmtDetail.setInt(3, qty);
                stmtDetail.setDouble(4, currentPrice);
                stmtDetail.setDouble(5, currentPrice * qty);
                stmtDetail.addBatch();
                
                stmtStock.setInt(1, qty);
                stmtStock.setInt(2, productId);
                stmtStock.addBatch();
            }
            stmtDetail.executeBatch();
            stmtStock.executeBatch();

            conn.commit();
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            return false;
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

    // --- 2. AMBIL DETAIL ITEM (Untuk Tabel Kanan) ---
    public List<Map<String, Object>> getOrderDetails(int orderId) {
        List<Map<String, Object>> details = new ArrayList<>();
        String sql = "SELECT p.name, d.quantity, d.price_at_moment, d.subtotal " +
                     "FROM order_details d " +
                     "JOIN products p ON d.product_id = p.product_id " +
                     "WHERE d.order_id = ?";

        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("name", rs.getString("name"));
                row.put("qty", rs.getInt("quantity"));
                row.put("price", rs.getDouble("price_at_moment"));
                row.put("subtotal", rs.getDouble("subtotal"));
                details.add(row);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return details;
    }

    // --- 3. AMBIL LAPORAN (LOGIC PENDAPATAN DIPERBAIKI) ---
    public List<Map<String, Object>> getTransactionsByDate(String mode) {
        List<Map<String, Object>> history = new ArrayList<>();
        
        // HANYA ambil status = 'paid'. Cancel/Pending tidak masuk omset.
        String sql = "SELECT o.order_id, o.order_date, o.total_amount, u.fullname " +
                     "FROM orders o " +
                     "JOIN users u ON o.user_id = u.user_id " +
                     "WHERE o.status = 'paid' "; 

        // Filter Waktu
        if (mode.equals("TODAY")) {
            sql += "AND DATE(o.order_date) = CURDATE() ";
        } else if (mode.equals("MONTH")) {
            sql += "AND MONTH(o.order_date) = MONTH(CURRENT_DATE()) AND YEAR(o.order_date) = YEAR(CURRENT_DATE()) ";
        }
        
        sql += "ORDER BY o.order_date DESC";

        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("order_id"));
                row.put("date", rs.getTimestamp("order_date"));
                row.put("total", rs.getDouble("total_amount"));
                row.put("cashier", rs.getString("fullname"));
                history.add(row);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return history;
    }

    // 1. SIMPAN PESANAN SEMENTARA (PENDING / OPEN BILL)
    public boolean savePendingOrder(int userId, Map<Integer, Integer> cartMap, String type, String tableInfo) {
        Connection conn = null;
        String sqlOrder = "INSERT INTO orders (user_id, total_amount, status, order_type, table_number) VALUES (?, 0, 'pending', ?, ?)";
        String sqlDetail = "INSERT INTO order_details (order_id, product_id, quantity, price_at_moment, subtotal) VALUES (?, ?, ?, ?, ?)";
        // Note: Stok sebaiknya BELUM dipotong saat pending, atau dipotong tapi bisa dikembalikan. 
        // Untuk restoran sederhana, biasanya stok dipotong saat pesan masuk dapur agar tidak overselling.
        String sqlStock = "UPDATE products SET stock = stock - ? WHERE product_id = ?";
        String sqlGetPrice = "SELECT price FROM products WHERE product_id = ?";

        try {
            conn = DatabaseConnect.getConnection();
            conn.setAutoCommit(false); 

            // Simpan Header (Total sementara 0 dulu, nanti dihitung ulang saat bayar)
            PreparedStatement stmtOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS);
            stmtOrder.setInt(1, userId);
            stmtOrder.setString(2, type);
            stmtOrder.setString(3, tableInfo);
            stmtOrder.executeUpdate();

            ResultSet rs = stmtOrder.getGeneratedKeys();
            int orderId = 0;
            if (rs.next()) orderId = rs.getInt(1);

            PreparedStatement stmtDetail = conn.prepareStatement(sqlDetail);
            PreparedStatement stmtStock = conn.prepareStatement(sqlStock);
            PreparedStatement stmtPrice = conn.prepareStatement(sqlGetPrice);

            for (Map.Entry<Integer, Integer> entry : cartMap.entrySet()) {
                int productId = entry.getKey();
                int qty = entry.getValue();

                stmtPrice.setInt(1, productId);
                ResultSet rsPrice = stmtPrice.executeQuery();
                double currentPrice = 0;
                if(rsPrice.next()) currentPrice = rsPrice.getDouble("price");

                stmtDetail.setInt(1, orderId);
                stmtDetail.setInt(2, productId);
                stmtDetail.setInt(3, qty);
                stmtDetail.setDouble(4, currentPrice);
                stmtDetail.setDouble(5, currentPrice * qty);
                stmtDetail.addBatch();
                
                // Potong stok saat pesan (agar dapur tau stok habis)
                stmtStock.setInt(1, qty);
                stmtStock.setInt(2, productId);
                stmtStock.addBatch();
            }
            stmtDetail.executeBatch();
            stmtStock.executeBatch();
            
            conn.commit();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) {}
            return false;
        } finally {
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
    }

// 2. AMBIL DAFTAR PESANAN PENDING (PERBAIKAN KOLOM DATE)
    public List<Map<String, Object>> getPendingOrders() {
        List<Map<String, Object>> list = new ArrayList<>();
        
        // PERBAIKAN DISINI: Ganti 'created_at' menjadi 'order_date'
        String sql = "SELECT order_id, table_number, order_type, order_date " + 
                     "FROM orders WHERE status = 'pending' ORDER BY order_date DESC";
                     
        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("order_id"));
                
                // Handle null safe (jika table/type kosong)
                String tbl = rs.getString("table_number");
                row.put("table", tbl == null ? "-" : tbl);
                
                String type = rs.getString("order_type");
                row.put("type", type == null ? "DINE_IN" : type);
                
                // PERBAIKAN DISINI JUGA:
                row.put("time", rs.getTimestamp("order_date")); 
                
                list.add(row);
            }
        } catch (Exception e) { 
            e.printStackTrace(); // Cek console kalau masih error
        }
        return list;
    }
    // 3. LOAD ITEM DARI ORDER PENDING KE KERANJANG
    public Map<Integer, Integer> loadPendingItems(int orderId) {
        Map<Integer, Integer> cart = new HashMap<>();
        String sql = "SELECT product_id, quantity FROM order_details WHERE order_id = ?";
        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                cart.put(rs.getInt("product_id"), rs.getInt("quantity"));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return cart;
    }

    // 4. UPDATE STATUS JADI PAID (SAAT BAYAR FINAL)
    // Sebenarnya ini agak tricky. Cara paling aman untuk sistem sederhana adalah:
    // Hapus order pending lama (kembalikan stok), lalu buat transaksi baru 'paid'.
    // Kenapa? Karena user mungkin menambah/mengurangi barang saat bayar.
    public void deleteOrder(int orderId) {
        // Balikin stok dulu
        String sqlRestock = "UPDATE products p JOIN order_details d ON p.product_id = d.product_id SET p.stock = p.stock + d.quantity WHERE d.order_id = ?";
        String sqlDelDetail = "DELETE FROM order_details WHERE order_id = ?";
        String sqlDelHead = "DELETE FROM orders WHERE order_id = ?";
        
        try (Connection conn = DatabaseConnect.getConnection()) {
            PreparedStatement s1 = conn.prepareStatement(sqlRestock);
            s1.setInt(1, orderId);
            s1.executeUpdate();
            
            PreparedStatement s2 = conn.prepareStatement(sqlDelDetail);
            s2.setInt(1, orderId);
            s2.executeUpdate();
            
            PreparedStatement s3 = conn.prepareStatement(sqlDelHead);
            s3.setInt(1, orderId);
            s3.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }
}