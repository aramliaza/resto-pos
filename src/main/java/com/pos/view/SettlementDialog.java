package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.SettlementDAO;
import com.pos.model.User;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class SettlementDialog extends JDialog {

    private final User currentUser;
    private final SettlementDAO dao;
    private final double systemTotal;

    public SettlementDialog(Frame parent, User user) {
        super(parent, "Tutup Kasir (End Shift)", true);
        this.currentUser = user;
        this.dao = new SettlementDAO();
        
        // Ambil data real-time dari database
        this.systemTotal = dao.getTodayCashSystem(user.getId());

        setSize(450, 500);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        initUI();
    }

    private void initUI() {
        JPanel content = new JPanel(new GridLayout(5, 1, 10, 10));
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(30, 30, 30, 30));

        // 1. INFO SYSTEM
        JLabel lblSys = new JLabel("Total Tunai di Sistem (Hari Ini)");
        lblSys.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        
        JLabel lblSysVal = new JLabel(CurrencyUtil.formatRp(systemTotal));
        lblSysVal.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblSysVal.setForeground(new Color(0, 120, 215)); // Biru

        // 2. INPUT AKTUAL
        JLabel lblInput = new JLabel("Masukkan Uang Fisik di Laci");
        lblInput.setFont(new Font("Segoe UI", Font.BOLD, 14));
        
        JTextField txtActual = new JTextField();
        txtActual.setFont(new Font("Segoe UI", Font.BOLD, 22));
        txtActual.setHorizontalAlignment(JTextField.CENTER);
        txtActual.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        txtActual.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "0");

        // 3. SELISIH (Real-time Calc)
        JLabel lblDiffLabel = new JLabel("Selisih:");
        JLabel lblDiffVal = new JLabel("Rp 0");
        lblDiffVal.setFont(new Font("Segoe UI", Font.BOLD, 18));
        
        txtActual.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { calc(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { calc(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { calc(); }
            void calc() {
                try {
                    double act = Double.parseDouble(txtActual.getText());
                    double diff = act - systemTotal;
                    lblDiffVal.setText(CurrencyUtil.formatRp(diff));
                    if(diff < 0) lblDiffVal.setForeground(Color.RED);
                    else if(diff > 0) lblDiffVal.setForeground(new Color(0, 160, 80));
                    else lblDiffVal.setForeground(Color.BLACK);
                } catch(Exception ex) {}
            }
        });

        // 4. TOMBOL SIMPAN & LOGOUT
        JButton btnClose = new JButton("TUTUP KASIR & LOGOUT");
        btnClose.setBackground(new Color(220, 53, 69)); // Merah
        btnClose.setForeground(Color.WHITE);
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnClose.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0; margin: 10,0,10,0");
        
        btnClose.addActionListener(e -> {
            try {
                double actual = Double.parseDouble(txtActual.getText());
                
                // Konfirmasi Akhir
                int confirm = JOptionPane.showConfirmDialog(this, 
                    "Anda akan menutup shift dengan selisih " + lblDiffVal.getText() + ".\nLanjut?",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION);
                
                if (confirm == JOptionPane.YES_OPTION) {
                    if (dao.saveSettlement(currentUser.getId(), systemTotal, actual)) {
                        JOptionPane.showMessageDialog(this, "Rekap Shift Berhasil Disimpan!");
                        // Redirect ke Login
                        new LoginFrame().setVisible(true);
                        dispose(); // Tutup dialog
                        ((JFrame)getParent()).dispose(); // Tutup Dashboard Utama
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Input harus angka!", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Add components
        JPanel p1 = new JPanel(new BorderLayout()); p1.setOpaque(false); p1.add(lblSys, BorderLayout.NORTH); p1.add(lblSysVal, BorderLayout.CENTER);
        JPanel p2 = new JPanel(new BorderLayout(0,5)); p2.setOpaque(false); p2.add(lblInput, BorderLayout.NORTH); p2.add(txtActual, BorderLayout.CENTER);
        JPanel p3 = new JPanel(new FlowLayout(FlowLayout.LEFT)); p3.setOpaque(false); p3.add(lblDiffLabel); p3.add(lblDiffVal);

        content.add(p1);
        content.add(p2);
        content.add(p3);
        content.add(new JLabel(" ")); // Spacer
        content.add(btnClose);

        add(content);
    }
}