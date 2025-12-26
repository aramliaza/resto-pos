package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.DashboardDAO;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class AdminDashboard extends JFrame {

    private final DashboardDAO dao;

    public AdminDashboard() {
        setTitle("Dashboard Statistik Admin");
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // Jangan EXIT, cuma tutup window
        
        dao = new DashboardDAO();
        initUI();
    }

    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(245, 247, 250));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 1. HEADER ---
        JLabel title = new JLabel("Overview Bisnis Hari Ini");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setBorder(new EmptyBorder(0, 0, 20, 0));
        mainPanel.add(title, BorderLayout.NORTH);

        // --- 2. CARDS PANEL (DATA STATISTIK) ---
        JPanel cardsPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        cardsPanel.setOpaque(false);
        cardsPanel.setPreferredSize(new Dimension(0, 150));

        // Ambil Data
        double omset = dao.getTodayRevenue();
        int trx = dao.getTodayTransactionCount();
        int lowStock = dao.getLowStockCount();

        cardsPanel.add(createCard("Omset Hari Ini", CurrencyUtil.formatRp(omset), new Color(0, 160, 80), "💰"));
        cardsPanel.add(createCard("Total Transaksi", String.valueOf(trx), new Color(0, 120, 215), "🧾"));
        cardsPanel.add(createCard("Stok Menipis", String.valueOf(lowStock) + " Item", new Color(220, 53, 69), "⚠️"));

        // --- 3. CHART & TABLE PANEL ---
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        // KIRI: Grafik Sederhana (Custom Paint)
        JPanel chartPanel = createSimpleBarChart(dao.getTopProducts());
        
        // KANAN: Tabel Detail
        JPanel listPanel = createTopProductList(dao.getTopProducts());

        centerPanel.add(chartPanel);
        centerPanel.add(listPanel);

        // Gabungkan
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.add(cardsPanel, BorderLayout.NORTH);
        content.add(centerPanel, BorderLayout.CENTER);

        mainPanel.add(content, BorderLayout.CENTER);
        add(mainPanel);
    }

    // --- HELPER: MEMBUAT KARTU STATISTIK ---
    private JPanel createCard(String title, String value, Color color, String icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        // Style FlatLaf: Rounded, Shadow, Left Border Color
        card.putClientProperty(FlatClientProperties.STYLE, 
            "arc: 15; border: 0,5,0,0, " + toHex(color) + ", 1, 10");
        card.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblTitle.setForeground(Color.GRAY);

        JLabel lblValue = new JLabel(value);
        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblValue.setForeground(new Color(50, 50, 50));

        JLabel lblIcon = new JLabel(icon);
        lblIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 40));

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setOpaque(false);
        textPanel.add(lblTitle);
        textPanel.add(lblValue);

        card.add(textPanel, BorderLayout.CENTER);
        card.add(lblIcon, BorderLayout.EAST);

        return card;
    }

    // --- HELPER: TABEL TOP PRODUK ---
    private JPanel createTopProductList(List<Map<String, Object>> data) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.putClientProperty(FlatClientProperties.STYLE, "arc: 15");
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("5 Menu Terlaris (All Time)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setBorder(new EmptyBorder(0, 0, 10, 0));

        String[] cols = {"Nama Menu", "Terjual"};
        String[][] rows = new String[data.size()][2];
        for (int i = 0; i < data.size(); i++) {
            rows[i][0] = (String) data.get(i).get("name");
            rows[i][1] = String.valueOf(data.get(i).get("qty")) + " Porsi";
        }

        JTable table = new JTable(rows, cols);
        table.setRowHeight(30);
        table.setEnabled(false); // Read only
        table.setShowVerticalLines(false);
        
        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    // --- HELPER: GRAFIK BATANG SEDERHANA (CUSTOM PAINT) ---
    private JPanel createSimpleBarChart(List<Map<String, Object>> data) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (data.isEmpty()) return;

                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int barWidth = (w - 40) / data.size();
                int maxQty = 0;
                
                // Cari nilai max untuk skala
                for (Map<String, Object> d : data) maxQty = Math.max(maxQty, (int) d.get("qty"));
                if(maxQty == 0) maxQty = 1;

                // Gambar Bar
                int x = 20;
                for (int i = 0; i < data.size(); i++) {
                    int qty = (int) data.get(i).get("qty");
                    int barHeight = (int) ((double) qty / maxQty * (h - 60));
                    
                    // Batang
                    g2.setColor(new Color(100, 180, 255));
                    g2.fillRoundRect(x, h - barHeight - 30, barWidth - 10, barHeight, 10, 10);
                    
                    // Text Angka
                    g2.setColor(Color.BLACK);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    String qStr = String.valueOf(qty);
                    g2.drawString(qStr, x + (barWidth-10)/2 - g2.getFontMetrics().stringWidth(qStr)/2, h - barHeight - 35);
                    
                    // Text Nama (Singkat)
                    String name = (String) data.get(i).get("name");
                    if(name.length() > 6) name = name.substring(0, 6) + "..";
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                    g2.drawString(name, x, h - 10);
                    
                    x += barWidth;
                }
            }
        };
        panel.setBackground(Color.WHITE);
        panel.putClientProperty(FlatClientProperties.STYLE, "arc: 15");
        panel.setLayout(new BorderLayout());
        
        JLabel title = new JLabel("Grafik Penjualan");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setBorder(new EmptyBorder(15, 15, 0, 0));
        panel.add(title, BorderLayout.NORTH);

        return panel;
    }
    
    private String toHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}