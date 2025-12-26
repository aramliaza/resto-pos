package com.pos;

import com.formdev.flatlaf.themes.FlatMacLightLaf;
import com.pos.view.LoginFrame;
import javax.swing.*;
import java.awt.*;

public class Main {
    public static void main(String[] args) {
        // 1. SETUP TEMA MODERN (FlatLaf)
        try {
            // Gunakan tema Mac Light (Bisa jalan di Windows/Linux juga)
            // Ini bikin tombol jadi bulat, shadow halus, warna lebih clean
            FlatMacLightLaf.setup();
            
            // 2. GLOBAL FONT (Pakai Segoe UI biar seperti Windows 11 / Web)
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
            
            // 3. WARNA AKSEN GLOBAL (Hijau Restoran Ikhwan)
            UIManager.put("Button.arc", 12); // Semua tombol jadi rounded
            UIManager.put("Component.arc", 12); // Input field rounded
            UIManager.put("ProgressBar.arc", 12);
            UIManager.put("TextComponent.arc", 12);
            
            // Warna Fokus (Garis pinggir saat diklik)
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.innerFocusWidth", 0);
            UIManager.put("Component.focusedBorderColor", new Color(0, 160, 80)); 

        } catch (Exception ex) {
            System.err.println("Gagal load tema");
        }

        // Jalankan Aplikasi
        SwingUtilities.invokeLater(() -> {
            new LoginFrame().setVisible(true);
        });
    }
}