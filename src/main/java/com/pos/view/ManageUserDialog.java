package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.UserDAO;
import com.pos.model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ManageUserDialog extends JDialog {

    private final UserDAO userDAO;
    private DefaultTableModel tableModel;
    private JTable table;
    
    private JTextField txtId, txtFullname, txtUsername;
    private JPasswordField txtPassword;
    private JComboBox<String> cmbRole;

    public ManageUserDialog(Frame parent) {
        super(parent, "Manajemen Pengguna", true);
        setSize(800, 500);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        
        userDAO = new UserDAO();
        initUI();
        loadData();
    }

    private void initUI() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(300, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0;

        JLabel title = new JLabel("Form User");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        formPanel.add(title, gbc);

        gbc.gridy++;
        formPanel.add(new JLabel("ID"), gbc);
        gbc.gridy++;
        txtId = createTextField(); txtId.setEditable(false);
        formPanel.add(txtId, gbc);

        gbc.gridy++;
        formPanel.add(new JLabel("Nama Lengkap"), gbc);
        gbc.gridy++;
        txtFullname = createTextField();
        formPanel.add(txtFullname, gbc);

        gbc.gridy++;
        formPanel.add(new JLabel("Username"), gbc);
        gbc.gridy++;
        txtUsername = createTextField();
        formPanel.add(txtUsername, gbc);

        gbc.gridy++;
        formPanel.add(new JLabel("Password"), gbc);
        gbc.gridy++;
        txtPassword = new JPasswordField();
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        formPanel.add(txtPassword, gbc);

        gbc.gridy++;
        formPanel.add(new JLabel("Role"), gbc);
        gbc.gridy++;
        cmbRole = new JComboBox<>(new String[]{"kasir", "admin"});
        formPanel.add(cmbRole, gbc);

        gbc.gridy++;
        JPanel btnPanel = new JPanel(new GridLayout(1, 3, 5, 0));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        JButton btnSave = createButton("Simpan", new Color(0, 160, 80));
        JButton btnDelete = createButton("Hapus", new Color(220, 53, 69));
        JButton btnClear = createButton("Reset", Color.GRAY);

        btnSave.addActionListener(e -> saveUser());
        btnDelete.addActionListener(e -> deleteUser());
        btnClear.addActionListener(e -> clearForm());

        btnPanel.add(btnSave); btnPanel.add(btnDelete); btnPanel.add(btnClear);
        gbc.gridy++; formPanel.add(btnPanel, gbc);
        gbc.gridy++; gbc.weighty = 1.0; formPanel.add(new JLabel(), gbc);

        // Table
        String[] cols = {"ID", "Nama", "Username", "Role"};
        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() != -1) populateForm(table.getSelectedRow());
        });

        add(formPanel, BorderLayout.WEST);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void loadData() {
        tableModel.setRowCount(0);
        // Pastikan UserDAO punya method getAllUsers()
        List<User> users = userDAO.getAllUsers(); 
        for (User u : users) {
            tableModel.addRow(new Object[]{u.getId(), u.getFullname(), u.getUsername(), u.getRole()});
        }
    }

    private void populateForm(int row) {
        txtId.setText(tableModel.getValueAt(row, 0).toString());
        txtFullname.setText(tableModel.getValueAt(row, 1).toString());
        txtUsername.setText(tableModel.getValueAt(row, 2).toString());
        cmbRole.setSelectedItem(tableModel.getValueAt(row, 3).toString());
        // Password tidak ditampilkan demi keamanan
    }

    private void saveUser() {
        try {
            User u = new User();
            u.setFullname(txtFullname.getText());
            u.setUsername(txtUsername.getText());
            u.setPassword(new String(txtPassword.getPassword()));
            u.setRole(cmbRole.getSelectedItem().toString());

            if (txtId.getText().isEmpty()) {
                userDAO.addUser(u); // Pastikan DAO ada method ini
            } else {
                u.setId(Integer.parseInt(txtId.getText()));
                userDAO.updateUser(u); // Pastikan DAO ada method ini
            }
            clearForm();
            loadData();
            JOptionPane.showMessageDialog(this, "User Berhasil Disimpan!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal: " + ex.getMessage());
        }
    }

    private void deleteUser() {
        if (!txtId.getText().isEmpty()) {
            int confirm = JOptionPane.showConfirmDialog(this, "Hapus User ini?", "Hapus", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                userDAO.deleteUser(Integer.parseInt(txtId.getText()));
                clearForm();
                loadData();
            }
        }
    }

    private void clearForm() {
        txtId.setText(""); txtFullname.setText(""); txtUsername.setText(""); txtPassword.setText(""); table.clearSelection();
    }

    private JTextField createTextField() {
        JTextField txt = new JTextField();
        txt.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        return txt;
    }
    
    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg); btn.setForeground(Color.WHITE);
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        return btn;
    }
}