package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.ProductDAO;
import com.pos.model.Product;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;

public class ManageProductDialog extends JDialog {

    private final ProductDAO productDAO;
    private DefaultTableModel tableModel;
    private JTable table;
    
    private JTextField txtId, txtName, txtPrice, txtStock, txtImage;
    private JComboBox<String> cmbCategory;
    private File selectedImageFile = null;

    public ManageProductDialog(Frame parent) {
        super(parent, "Master Data Produk", true);
        setSize(950, 600);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        
        productDAO = new ProductDAO();
        initUI();
        loadData();
    }

    private void initUI() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(350, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridx = 0; gbc.gridy = 0;

        JLabel title = new JLabel("Form Produk"); title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        formPanel.add(title, gbc);

        gbc.gridy++; formPanel.add(new JLabel("Nama Menu"), gbc);
        gbc.gridy++; txtName = createTextField(); formPanel.add(txtName, gbc);

        gbc.gridy++; formPanel.add(new JLabel("Harga"), gbc);
        gbc.gridy++; txtPrice = createTextField(); formPanel.add(txtPrice, gbc);

        gbc.gridy++; formPanel.add(new JLabel("Stok"), gbc);
        gbc.gridy++; txtStock = createTextField(); formPanel.add(txtStock, gbc);

        gbc.gridy++; formPanel.add(new JLabel("Kategori"), gbc);
        gbc.gridy++; cmbCategory = new JComboBox<>(new String[]{"Makanan Berat", "Minuman", "Snack"}); formPanel.add(cmbCategory, gbc);

        // IMAGE CHOOSER
        gbc.gridy++; formPanel.add(new JLabel("Gambar"), gbc);
        gbc.gridy++; 
        JPanel imgP = new JPanel(new BorderLayout(5,0)); imgP.setOpaque(false);
        txtImage = createTextField(); txtImage.setEditable(false);
        JButton btnBrowse = new JButton("Browse"); btnBrowse.addActionListener(e -> chooseImage());
        imgP.add(txtImage, BorderLayout.CENTER); imgP.add(btnBrowse, BorderLayout.EAST);
        formPanel.add(imgP, gbc);

        // ID HIDDEN
        txtId = new JTextField();

        // BUTTONS
        gbc.gridy++; JPanel bp = new JPanel(new GridLayout(1, 3, 5, 0)); bp.setOpaque(false); bp.setBorder(new EmptyBorder(10,0,0,0));
        JButton save = new JButton("Simpan"); save.setBackground(new Color(0,160,80)); save.setForeground(Color.WHITE);
        save.addActionListener(e -> saveProduct());
        JButton del = new JButton("Hapus"); del.setBackground(Color.RED); del.setForeground(Color.WHITE);
        del.addActionListener(e -> deleteProduct());
        JButton clr = new JButton("Reset"); clr.addActionListener(e -> clearForm());
        bp.add(save); bp.add(del); bp.add(clr);
        formPanel.add(bp, gbc);

        gbc.gridy++; gbc.weighty=1.0; formPanel.add(new JLabel(), gbc);

        // TABLE
        String[] cols = {"ID", "Nama", "Harga", "Stok", "Kategori", "Gambar"};
        tableModel = new DefaultTableModel(cols, 0) { public boolean isCellEditable(int row, int col) { return false; } };
        table = new JTable(tableModel); table.setRowHeight(30);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() != -1) populateForm(table.getSelectedRow());
        });

        add(formPanel, BorderLayout.WEST);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private void chooseImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedImageFile = fc.getSelectedFile();
            txtImage.setText(selectedImageFile.getName());
        }
    }

    private void loadData() {
        tableModel.setRowCount(0);
        for (Product p : productDAO.getAllProducts()) {
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getPrice(), p.getStock(), p.getCategory(), p.getImage()});
        }
    }

    private void populateForm(int row) {
        txtId.setText(tableModel.getValueAt(row, 0).toString());
        txtName.setText(tableModel.getValueAt(row, 1).toString());
        txtPrice.setText(tableModel.getValueAt(row, 2).toString());
        txtStock.setText(tableModel.getValueAt(row, 3).toString());
        cmbCategory.setSelectedItem(tableModel.getValueAt(row, 4).toString());
        Object img = tableModel.getValueAt(row, 5);
        txtImage.setText(img != null ? img.toString() : "");
        selectedImageFile = null;
    }

    private void saveProduct() {
        try {
            String name = txtName.getText();
            double price = Double.parseDouble(txtPrice.getText());
            int stock = Integer.parseInt(txtStock.getText());
            String cat = cmbCategory.getSelectedItem().toString();
            String imgName = txtImage.getText();

            if (selectedImageFile != null) {
                String uploaded = productDAO.uploadImage(selectedImageFile);
                if (uploaded != null) imgName = uploaded;
            }

            Product p = new Product();
            p.setName(name); p.setPrice(price); p.setStock(stock); p.setCategory(cat); p.setImage(imgName);

            if (txtId.getText().isEmpty()) productDAO.addProduct(p);
            else { p.setId(Integer.parseInt(txtId.getText())); productDAO.updateProduct(p); }
            
            clearForm(); loadData(); JOptionPane.showMessageDialog(this, "Sukses!");
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Error input!"); }
    }

    private void deleteProduct() {
        if (!txtId.getText().isEmpty() && JOptionPane.showConfirmDialog(this, "Hapus?", "Konfirmasi", JOptionPane.YES_NO_OPTION) == 0) {
            productDAO.deleteProduct(Integer.parseInt(txtId.getText()));
            clearForm(); loadData();
        }
    }

    private void clearForm() {
        txtId.setText(""); txtName.setText(""); txtPrice.setText(""); txtStock.setText(""); txtImage.setText(""); selectedImageFile = null; table.clearSelection();
    }

    private JTextField createTextField() {
        JTextField t = new JTextField(); t.putClientProperty(FlatClientProperties.STYLE, "arc:10; margin:5,10,5,10"); return t;
    }
}