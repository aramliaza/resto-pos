package com.pos.dao;

import com.pos.config.DatabaseConnect;
import com.pos.model.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.nio.file.*;

public class ProductDAO {

    // --- FUNGSI UPLOAD GAMBAR (FIXED) ---
    public String uploadImage(File sourceFile) {
        try {
            // Simpan di folder "images" di root project
            String destDir = "images" + File.separator; 
            
            // Buat folder jika belum ada
            File folder = new File(destDir);
            if (!folder.exists()) {
                folder.mkdirs();
            }

            // Nama file unik (Timestamp + Nama Asli)
            String fileName = System.currentTimeMillis() + "_" + sourceFile.getName();
            Path destPath = Paths.get(destDir + fileName);

            // Copy file
            Files.copy(sourceFile.toPath(), destPath, StandardCopyOption.REPLACE_EXISTING);
            
            return fileName; // Kembalikan nama file untuk DB
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        
        // PERUBAHAN DISINI: Tambahkan WHERE p.is_active = 1
        String sql = "SELECT p.*, c.name AS category_name " +
                     "FROM products p " +
                     "LEFT JOIN categories c ON p.category_id = c.category_id " +
                     "WHERE p.is_active = 1 " +  // <--- INI KUNCINYA
                     "ORDER BY p.name ASC";

        try (Connection conn = DatabaseConnect.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Product p = new Product();
                p.setId(rs.getInt("product_id"));
                p.setName(rs.getString("name"));
                p.setPrice(rs.getDouble("price"));
                p.setStock(rs.getInt("stock"));
                
                String img = rs.getString("image");
                p.setImage((img == null || img.isEmpty()) ? "default.png" : img);
                
                String cat = rs.getString("category_name");
                p.setCategory(cat == null ? "Umum" : cat);

                list.add(p);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
    
    public boolean addProduct(Product p) {
        String sql = "INSERT INTO products (name, price, stock, image, category_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, p.getName());
            stmt.setDouble(2, p.getPrice());
            stmt.setInt(3, p.getStock());
            stmt.setString(4, p.getImage());
            stmt.setInt(5, getCategoryIdByName(p.getCategory()));
            
            stmt.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateProduct(Product p) {
        String sql = "UPDATE products SET name=?, price=?, stock=?, image=?, category_id=? WHERE product_id=?";
        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, p.getName());
            stmt.setDouble(2, p.getPrice());
            stmt.setInt(3, p.getStock());
            stmt.setString(4, p.getImage());
            stmt.setInt(5, getCategoryIdByName(p.getCategory()));
            stmt.setInt(6, p.getId());
            
            stmt.executeUpdate();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    

    public void deleteProduct(int id) {
        // PERUBAHAN DISINI: Bukan DELETE FROM, tapi UPDATE is_active = 0
        String sql = "UPDATE products SET is_active = 0 WHERE product_id = ?";
        
        try (Connection conn = DatabaseConnect.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            stmt.executeUpdate();
            
            System.out.println("Produk ID " + id + " berhasil di-soft delete.");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private int getCategoryIdByName(String catName) {
        if (catName == null) return 1;
        if (catName.equalsIgnoreCase("Minuman")) return 2;
        if (catName.equalsIgnoreCase("Snack")) return 3;
        return 1; 
    }
}