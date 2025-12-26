package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.OrderDAO;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;

public class SalesReportDialog extends JDialog {

    private final OrderDAO orderDAO;
    
    // UI Components
    private JTable tableTrx;
    private DefaultTableModel modelTrx;
    private JTable tableDetail;
    private DefaultTableModel modelDetail;
    
    private JLabel lblTotalTrx;
    private JLabel lblTotalOmset;
    private JComboBox<String> cmbFilter;

    // Colors
    private final Color COL_PRIMARY = new Color(0, 160, 80);
    private final Color COL_BG = new Color(248, 249, 250);

    public SalesReportDialog(Frame parent) {
        super(parent, "Laporan Penjualan & Keuangan", true);
        setSize(1100, 700);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        
        orderDAO = new OrderDAO();

        initUI();
        loadTransactions("TODAY"); // Default load hari ini
    }

    private void initUI() {
        // --- 1. HEADER (DASHBOARD) ---
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        // Top Section: Judul & Filter
        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        
        JLabel title = new JLabel("Laporan Penjualan");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        filterPanel.setOpaque(false);
        filterPanel.add(new JLabel("Periode: "));
        
        String[] filters = {"Hari Ini", "Bulan Ini", "Semua Data"};
        cmbFilter = new JComboBox<>(filters);
        cmbFilter.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cmbFilter.addActionListener(e -> {
            String selected = (String) cmbFilter.getSelectedItem();
            if ("Hari Ini".equals(selected)) loadTransactions("TODAY");
            else if ("Bulan Ini".equals(selected)) loadTransactions("MONTH");
            else loadTransactions("ALL");
        });
        filterPanel.add(cmbFilter);
        
        topSection.add(title, BorderLayout.WEST);
        topSection.add(filterPanel, BorderLayout.EAST);

        // Stats Cards Section
        JPanel statsPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        statsPanel.setOpaque(false);
        statsPanel.setBorder(new EmptyBorder(20, 0, 0, 0));
        
        lblTotalTrx = new JLabel("0", SwingConstants.LEFT);
        lblTotalOmset = new JLabel("Rp 0", SwingConstants.LEFT);
        
        statsPanel.add(createSummaryCard("Total Transaksi", lblTotalTrx, new Color(0, 120, 215)));
        statsPanel.add(createSummaryCard("Total Omset (Paid)", lblTotalOmset, COL_PRIMARY));

        headerPanel.add(topSection, BorderLayout.NORTH);
        headerPanel.add(statsPanel, BorderLayout.CENTER);
        
        add(headerPanel, BorderLayout.NORTH);

        // --- 2. MAIN CONTENT (SPLIT TABLE) ---
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(600);
        splitPane.setResizeWeight(0.6);
        splitPane.setBorder(null);
        splitPane.setDividerSize(5);

        // KIRI: TABEL MASTER (DAFTAR TRANSAKSI)
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(Color.WHITE);
        leftPanel.setBorder(new EmptyBorder(10, 10, 10, 5));
        
        String[] colsTrx = {"ID", "Waktu", "Kasir", "Total"};
        modelTrx = new DefaultTableModel(colsTrx, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tableTrx = new JTable(modelTrx);
        styleTable(tableTrx);
        
        // Event Klik Baris
        tableTrx.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tableTrx.getSelectedRow() != -1) {
                int id = Integer.parseInt(tableTrx.getValueAt(tableTrx.getSelectedRow(), 0).toString());
                loadDetails(id);
            }
        });

        JScrollPane scrollTrx = new JScrollPane(tableTrx);
        scrollTrx.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
        
        leftPanel.add(new JLabel("📋 Daftar Transaksi") {{ 
            setFont(new Font("Segoe UI", Font.BOLD, 14)); 
            setBorder(new EmptyBorder(0,0,10,0)); 
        }}, BorderLayout.NORTH);
        leftPanel.add(scrollTrx, BorderLayout.CENTER);

        // KANAN: TABEL DETAIL (RINCIAN BARANG)
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setBorder(new EmptyBorder(10, 5, 10, 10));

        String[] colsDetail = {"Menu", "Qty", "Harga", "Subtotal"};
        modelDetail = new DefaultTableModel(colsDetail, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tableDetail = new JTable(modelDetail);
        styleTable(tableDetail);
        
        JScrollPane scrollDetail = new JScrollPane(tableDetail);
        scrollDetail.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));

        rightPanel.add(new JLabel("🧾 Rincian Barang") {{ 
            setFont(new Font("Segoe UI", Font.BOLD, 14)); 
            setBorder(new EmptyBorder(0,0,10,0)); 
        }}, BorderLayout.NORTH);
        rightPanel.add(scrollDetail, BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        
        // Container agar background splitpane bersih
        JPanel contentWrapper = new JPanel(new BorderLayout());
        contentWrapper.setBackground(Color.WHITE);
        contentWrapper.add(splitPane, BorderLayout.CENTER);
        
        add(contentWrapper, BorderLayout.CENTER);

        // --- 3. FOOTER (PRINT BUTTON) ---
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(COL_BG);
        footer.setBorder(new EmptyBorder(15, 20, 15, 20));

        JButton btnPrint = new JButton("🖨️ Cetak Laporan");
        btnPrint.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnPrint.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 8,20,8,20");
        btnPrint.addActionListener(e -> printReport());

        JLabel lblInfo = new JLabel("Hanya menampilkan transaksi dengan status 'PAID'");
        lblInfo.setForeground(Color.GRAY);
        lblInfo.setFont(new Font("Segoe UI", Font.ITALIC, 12));

        footer.add(btnPrint, BorderLayout.EAST);
        footer.add(lblInfo, BorderLayout.WEST);
        
        add(footer, BorderLayout.SOUTH);
    }

    // --- LOGIC LOAD DATA ---
    private void loadTransactions(String mode) {
        modelTrx.setRowCount(0);
        modelDetail.setRowCount(0); // Reset detail
        
        // Panggil DAO
        List<Map<String, Object>> data = orderDAO.getTransactionsByDate(mode);
        
        double totalOmset = 0;
        int totalTrx = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm");

        for (Map<String, Object> row : data) {
            double amount = (double) row.get("total");
            totalOmset += amount;
            totalTrx++;
            
            // Format Tanggal
            String dateStr;
            try {
                dateStr = sdf.format(row.get("date"));
            } catch (Exception e) { dateStr = "-"; }

            modelTrx.addRow(new Object[]{
                row.get("id"),
                dateStr,
                row.get("cashier"),
                CurrencyUtil.formatRp(amount)
            });
        }
        
        // Update Kartu Statistik
        lblTotalTrx.setText(totalTrx + " Transaksi");
        lblTotalOmset.setText(CurrencyUtil.formatRp(totalOmset));
    }

    private void loadDetails(int orderId) {
        modelDetail.setRowCount(0);
        List<Map<String, Object>> details = orderDAO.getOrderDetails(orderId);
        
        for (Map<String, Object> d : details) {
            modelDetail.addRow(new Object[]{
                d.get("name"),
                d.get("qty"),
                CurrencyUtil.formatRp((double) d.get("price")),
                CurrencyUtil.formatRp((double) d.get("subtotal"))
            });
        }
    }

    // --- LOGIC PRINT ---
    private void printReport() {
        try {
            MessageFormat header = new MessageFormat("Laporan Penjualan (" + cmbFilter.getSelectedItem() + ")");
            MessageFormat footer = new MessageFormat("Halaman {0,number,integer}");
            
            // Print tabel transaksi (kiri)
            boolean complete = tableTrx.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            
            if (complete) {
                JOptionPane.showMessageDialog(this, "Pencetakan Selesai!", "Info", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (PrinterException pe) {
            JOptionPane.showMessageDialog(this, "Gagal Mencetak: " + pe.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- UI HELPER: STYLE CARD ---
    private JPanel createSummaryCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(250, 252, 255));
        
        // Border dengan aksen warna di kiri
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230), 1, true),
            new EmptyBorder(15, 20, 15, 20)
        ));
        card.putClientProperty(FlatClientProperties.STYLE, 
            "arc: 15; border: 0,5,0,0, " + toHex(accentColor) + ", 1, 15");

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblTitle.setForeground(Color.GRAY);
        
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        valueLabel.setForeground(new Color(40, 40, 40));

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    // --- UI HELPER: STYLE TABLE (Rata Kanan & Warna) ---
    private void styleTable(JTable table) {
        table.setRowHeight(35);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(240, 240, 240));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(248, 249, 250));
        table.getTableHeader().setForeground(Color.DARK_GRAY);
        
        // Custom Renderer
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean isSel, boolean hasFoc, int r, int c) {
                super.getTableCellRendererComponent(t, v, isSel, hasFoc, r, c);
                
                String colName = t.getColumnName(c);
                
                // Rata Kanan untuk Uang
                if (colName.contains("Total") || colName.contains("Harga") || colName.contains("Subtotal")) {
                    setHorizontalAlignment(JLabel.RIGHT);
                    setForeground(COL_PRIMARY);
                    setFont(new Font("Segoe UI", Font.BOLD, 12));
                } 
                // Rata Tengah untuk ID & Qty
                else if (colName.equals("ID") || colName.equals("Qty")) {
                    setHorizontalAlignment(JLabel.CENTER);
                    setForeground(Color.BLACK);
                    setFont(new Font("Segoe UI", Font.PLAIN, 12));
                } 
                // Default Rata Kiri
                else {
                    setHorizontalAlignment(JLabel.LEFT);
                    setForeground(Color.BLACK);
                    setFont(new Font("Segoe UI", Font.PLAIN, 12));
                }
                
                if (isSel) {
                    setBackground(new Color(230, 245, 240)); // Hijau muda saat dipilih
                    setForeground(Color.BLACK);
                } else {
                    setBackground(Color.WHITE);
                }
                
                setBorder(new EmptyBorder(0, 10, 0, 10)); // Padding cell
                return this;
            }
        });
    }
    
    // Helper convert Color to Hex string for FlatLaf
    private String toHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}