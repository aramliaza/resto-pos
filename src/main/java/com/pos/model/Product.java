package com.pos.model;

public class Product {
    private int id;
    private String name;
    private double price;
    private int stock;
    private String category;
    private String image; // Nama file gambar

    public Product() {}

    // Constructor Lengkap
    public Product(int id, String name, double price, int stock, String image, String category) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.image = image;
        this.category = category;
    }

    // --- GETTERS ---
    public int getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public String getCategory() { return category; }
    public String getImage() { return image; }

    // --- SETTERS ---
    public void setId(int id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }
    public void setStock(int stock) { this.stock = stock; }
    public void setCategory(String category) { this.category = category; }
    public void setImage(String image) { this.image = image; }
}