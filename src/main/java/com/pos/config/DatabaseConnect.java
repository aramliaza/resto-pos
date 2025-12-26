package com.pos.config;

import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnect {
    
    private static final String URL = "jdbc:mysql://localhost:3306/db_restoran_ikhwan_berkah";
    private static final String USER = "root";
    private static final String PASS = ""; 
    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASS);
        } catch (Exception e) {
            System.err.println("Koneksi Gagal: " + e.getMessage());
            return null;
        }
    }
}