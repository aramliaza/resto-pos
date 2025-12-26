package com.pos.view;

import com.pos.dao.OrderDAO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;

public class PendingListDialog extends JDialog {

    private int selectedOrderId = -1; // Hasil yang dipilih

    public PendingListDialog(Frame parent) {
        super(parent, "Daftar Pesanan Aktif (Pending)", true);
        setSize(600, 400);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        String[] cols = {"ID", "Meja / Nama", "Tipe", "Waktu Pesan"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(30);
        
        OrderDAO dao = new OrderDAO();
        List<Map<String, Object>> list = dao.getPendingOrders();
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");

        for (Map<String, Object> row : list) {
            model.addRow(new Object[]{
                row.get("id"),
                row.get("table"),
                row.get("type"),
                sdf.format(row.get("time"))
            });
        }

        JButton btnLoad = new JButton("Pilih / Load Pesanan");
        btnLoad.setBackground(new Color(0, 160, 80));
        btnLoad.setForeground(Color.WHITE);
        btnLoad.setFont(new Font("Segoe UI", Font.BOLD, 14));
        
        btnLoad.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row != -1) {
                selectedOrderId = Integer.parseInt(table.getValueAt(row, 0).toString());
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Pilih baris dulu!");
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(btnLoad, BorderLayout.SOUTH);
    }

    public int getSelectedOrderId() {
        return selectedOrderId;
    }
}