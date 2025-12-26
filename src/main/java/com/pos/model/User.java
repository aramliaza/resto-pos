package com.pos.model;

public class User {
    private int id;
    private String username;
    private String password;
    private String role;
    private String fullname;

    // 1. Constructor Kosong (Wajib untuk 'new User()')
    public User() {}

    // 2. Constructor Lengkap (Dipakai saat Login)
    public User(int id, String username, String password, String role, String fullname) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
        this.fullname = fullname;
    }

    // --- GETTERS (Untuk Mengambil Data) ---
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; } // Kemarin ini kurang
    public String getRole() { return role; }
    public String getFullname() { return fullname; }

    // --- SETTERS (Untuk Mengisi Data - INI YANG KEMARIN HILANG) ---
    public void setId(int id) { this.id = id; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setRole(String role) { this.role = role; }
    public void setFullname(String fullname) { this.fullname = fullname; }
}