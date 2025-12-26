package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

public class QrisDialog extends JDialog {

    private boolean paymentSuccess = false;

    public QrisDialog(Frame parent, double totalAmount) {
        super(parent, "Scan QRIS", true);
        setSize(400, 550);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(20, 20, 20, 20));

        // 1. JUDUL & TOTAL
        JPanel header = new JPanel(new GridLayout(2, 1, 5, 5));
        header.setOpaque(false);
        
        JLabel lblTitle = new JLabel("Scan untuk Membayar", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        
        JLabel lblTotal = new JLabel(CurrencyUtil.formatRp(totalAmount), SwingConstants.CENTER);
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblTotal.setForeground(new Color(0, 160, 80)); // Hijau

        header.add(lblTitle);
        header.add(lblTotal);

        // 2. GAMBAR QRIS
        JLabel lblQr = new JLabel();
        lblQr.setHorizontalAlignment(SwingConstants.CENTER);
        lblQr.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
        
        // Load Gambar QRIS Toko
        File qrisFile = new File("images/qris_toko.png");
        if (qrisFile.exists()) {
            ImageIcon icon = new ImageIcon(qrisFile.getAbsolutePath());
            Image img = icon.getImage().getScaledInstance(250, 250, Image.SCALE_SMOOTH);
            lblQr.setIcon(new ImageIcon(img));
        } else {
            // Placeholder jika gambar belum ada
            lblQr.setText("<html><center>File 'images/qris_toko.png'<br>Tidak Ditemukan</center></html>");
            lblQr.setForeground(Color.RED);
        }

        // 3. INSTRUKSI & TOMBOL KONFIRMASI
        JPanel footer = new JPanel(new GridLayout(2, 1, 10, 10));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(20, 0, 0, 0));

        JLabel lblInfo = new JLabel("<html><center>Cek aplikasi merchant Anda.<br>Jika uang sudah masuk, klik tombol di bawah.</center></html>", SwingConstants.CENTER);
        lblInfo.setForeground(Color.GRAY);
        
        JButton btnConfirm = new JButton("VERIFIKASI PEMBAYARAN MASUK");
        btnConfirm.setBackground(new Color(0, 160, 80));
        btnConfirm.setForeground(Color.WHITE);
        btnConfirm.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnConfirm.setPreferredSize(new Dimension(0, 45));
        btnConfirm.putClientProperty(FlatClientProperties.STYLE, "arc: 15; borderWidth: 0");
        btnConfirm.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btnConfirm.addActionListener(e -> {
            int check = JOptionPane.showConfirmDialog(this, 
                "Apakah Anda yakin dana sebesar " + CurrencyUtil.formatRp(totalAmount) + " sudah masuk?",
                "Konfirmasi Kasir", JOptionPane.YES_NO_OPTION);
            
            if (check == JOptionPane.YES_OPTION) {
                paymentSuccess = true;
                dispose(); // Tutup Dialog
            }
        });

        footer.add(lblInfo);
        footer.add(btnConfirm);

        content.add(header, BorderLayout.NORTH);
        content.add(lblQr, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);

        add(content);
    }

    public boolean isPaymentSuccess() {
        return paymentSuccess;
    }
}