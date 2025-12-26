package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.dao.OrderDAO;
import com.pos.dao.ProductDAO;
import com.pos.model.Product;
import com.pos.model.User;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CashierDashboard extends JFrame {

    private final User currentUser;

    // Data
    private List<Product> productList;
    private List<Product> filteredList;
    private final Map<Integer, Integer> cartMap = new HashMap<>();
    private String currentCategory = "Semua";
    private String searchQuery = "";

    // --- VARIABEL BARU UNTUK FITUR RESTORAN ---
    private int currentPendingOrderId = -1; // -1 artinya order baru, >0 artinya sedang edit order pending
    private JRadioButton rbDineIn, rbTakeAway;
    private JTextField txtTableInfo;
    // ------------------------------------------

    // UI Components
    private JPanel menuPanel;
    private JPanel cartContainer;
    private JLabel totalLabel;
    private JButton selectedCategoryButton = null;
    private JTextField txtSearch;

    // Colors
    private final Color COL_PRIMARY = new Color(0, 160, 80);
    private final Color COL_BG_MAIN = new Color(248, 249, 250);
    private final Dimension CARD_SIZE = new Dimension(190, 250);

    public CashierDashboard(User user) {
        this.currentUser = user;
        setTitle("POS System - " + user.getFullname() + " (" + user.getRole().toUpperCase() + ")");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Load Data
        ProductDAO dao = new ProductDAO();
        productList = dao.getAllProducts();
        filteredList = productList;

        initUI();
    }

    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(COL_BG_MAIN);
        setContentPane(mainPanel);

        // TOP BAR
        JPanel topBar = setupTopBar();
        mainPanel.add(topBar, BorderLayout.NORTH);

        // CONTENT
        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setOpaque(false);

        // LEFT: MENU
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setOpaque(false);
        leftPanel.setBorder(new EmptyBorder(10, 20, 10, 20));

        JPanel categoryPanel = setupCategoryPanel();
        leftPanel.add(categoryPanel, BorderLayout.NORTH);

        menuPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 15, 15));
        menuPanel.setOpaque(false);

        JScrollPane menuScroll = new JScrollPane(menuPanel);
        menuScroll.setBorder(null);
        menuScroll.setOpaque(false);
        menuScroll.getViewport().setOpaque(false);
        menuScroll.getVerticalScrollBar().setUnitIncrement(20);

        leftPanel.add(menuScroll, BorderLayout.CENTER);

        // RIGHT: CART (SIDEBAR)
        JPanel rightPanel = setupSidebar();

        contentPanel.add(leftPanel, BorderLayout.CENTER);
        contentPanel.add(rightPanel, BorderLayout.EAST);

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        applyFilters();
        refreshCartView();
    }

    // --- SIDEBAR (KERANJANG & INPUT PESANAN) ---
    private JPanel setupSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(420, 0));
        sidebar.setBackground(Color.WHITE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(230, 230, 230)));

        // 1. HEADER
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(25, 20, 10, 20));

        JLabel title = new JLabel("Keranjang");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));

        JPanel userBadge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userBadge.setBackground(Color.WHITE);
        userBadge.add(new JLabel(currentUser.getFullname()) {{
            setFont(new Font("Segoe UI", Font.BOLD, 13));
        }});
        userBadge.add(new JLabel(createAvatarIcon(currentUser.getFullname(), 38)));
        header.add(title, BorderLayout.WEST);
        header.add(userBadge, BorderLayout.EAST);

        // 2. ORDER INFO (TIPE & MEJA) - BARU
        JPanel orderInfoPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        orderInfoPanel.setBackground(Color.WHITE);
        orderInfoPanel.setBorder(new EmptyBorder(0, 20, 10, 20));

        // Radio Button
        JPanel typePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        typePanel.setOpaque(false);
        ButtonGroup bgType = new ButtonGroup();
        rbDineIn = new JRadioButton("Makan Sini");
        rbTakeAway = new JRadioButton("Take Away");
        rbDineIn.setSelected(true);
        rbDineIn.setOpaque(false);
        rbTakeAway.setOpaque(false);
        bgType.add(rbDineIn);
        bgType.add(rbTakeAway);
        typePanel.add(rbDineIn);
        typePanel.add(rbTakeAway);

        // Input Meja
        txtTableInfo = new JTextField();
        txtTableInfo.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nomor Meja (Cth: 5)");
        txtTableInfo.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");

        // Logic ganti placeholder
        java.awt.event.ActionListener typeListener = e -> {
            if (rbDineIn.isSelected())
                txtTableInfo.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nomor Meja (Cth: 5)");
            else txtTableInfo.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nama Pelanggan (Cth: Ikhwan)");
            txtTableInfo.repaint();
        };
        rbDineIn.addActionListener(typeListener);
        rbTakeAway.addActionListener(typeListener);

        orderInfoPanel.add(typePanel);
        orderInfoPanel.add(txtTableInfo);

        // Gabung Header + Info
        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(header, BorderLayout.NORTH);
        topContainer.add(orderInfoPanel, BorderLayout.CENTER);
        sidebar.add(topContainer, BorderLayout.NORTH);

        // 3. CART LIST
        cartContainer = new JPanel();
        cartContainer.setLayout(new BoxLayout(cartContainer, BoxLayout.Y_AXIS));
        cartContainer.setBackground(Color.WHITE);
        cartContainer.setBorder(new EmptyBorder(10, 15, 10, 15));

        JScrollPane scroll = new JScrollPane(cartContainer);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sidebar.add(scroll, BorderLayout.CENTER);

        // 4. FOOTER (TOTAL & ACTION BUTTONS)
        JPanel footer = new JPanel(new BorderLayout(0, 10));
        footer.setBackground(new Color(250, 252, 255));
        footer.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Info Total
        JPanel totalPanel = new JPanel(new BorderLayout());
        totalPanel.setOpaque(false);
        totalPanel.add(new JLabel("Total Tagihan"), BorderLayout.NORTH);
        totalLabel = new JLabel("Rp 0", SwingConstants.RIGHT);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        totalPanel.add(totalLabel, BorderLayout.CENTER);

        // Panel Tombol Aksi (HOLD / LOAD) - BARU
        JPanel actionPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        actionPanel.setOpaque(false);

        JButton btnHold = new JButton("Simpan (Dapur)");
        btnHold.setBackground(new Color(255, 193, 7)); // Kuning
        btnHold.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnHold.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");

        JButton btnLoad = new JButton("Load Order");
        btnLoad.setBackground(new Color(23, 162, 184)); // Biru
        btnLoad.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLoad.setForeground(Color.WHITE);
        btnLoad.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");

        actionPanel.add(btnHold);
        actionPanel.add(btnLoad);

        // Tombol Bayar
        JButton checkoutBtn = new JButton("Bayar Sekarang");
        checkoutBtn.setBackground(COL_PRIMARY);
        checkoutBtn.setForeground(Color.WHITE);
        checkoutBtn.setPreferredSize(new Dimension(0, 50));
        checkoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        checkoutBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 15; borderWidth: 0;");

        // --- LOGIC TOMBOL ---
        btnHold.addActionListener(e -> processHoldOrder());
        btnLoad.addActionListener(e -> processLoadOrder());
        checkoutBtn.addActionListener(e -> processCheckout());

        footer.add(totalPanel, BorderLayout.NORTH);
        footer.add(actionPanel, BorderLayout.CENTER);
        footer.add(checkoutBtn, BorderLayout.SOUTH);

        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }


    // --- LOGIC HOLD (SIMPAN & CETAK DAPUR) ---
    private void processHoldOrder() {
        if (cartMap.isEmpty()) return;
        String type = rbDineIn.isSelected() ? "DINE_IN" : "TAKE_AWAY";
        String table = txtTableInfo.getText();
        if(table.isEmpty()) { JOptionPane.showMessageDialog(this, "Isi Nomor Meja/Nama dulu!"); return; }

        OrderDAO dao = new OrderDAO();
        // Hapus yang lama jika sedang edit
        if (currentPendingOrderId != -1) dao.deleteOrder(currentPendingOrderId);
        
        if (dao.savePendingOrder(currentUser.getId(), cartMap, type, table)) {
            
            // --- CETAK KE DAPUR ---
            int printKitchen = JOptionPane.showConfirmDialog(this, 
                "Pesanan Tersimpan!\nCetak Struk untuk Dapur?", 
                "Cetak", JOptionPane.YES_NO_OPTION);
                
            if (printKitchen == JOptionPane.YES_OPTION) {
                com.pos.util.KitchenPrinter.print(
                    currentUser, 
                    new HashMap<>(cartMap), 
                    productList, 
                    type, 
                    table
                );
            }
            // ----------------------

            resetCart();
        }
    }

    // --- LOGIC LOAD (AMBIL PENDING) ---
    private void processLoadOrder() {
        if (!cartMap.isEmpty()) {
            int confirm = JOptionPane.showConfirmDialog(this, "Keranjang saat ini akan dihapus. Lanjut?", "Warning", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
        }

        // Buka Dialog Daftar Pending
        PendingListDialog dialog = new PendingListDialog(this);
        dialog.setVisible(true);
        int orderId = dialog.getSelectedOrderId();

        if (orderId != -1) {
            OrderDAO dao = new OrderDAO();
            cartMap.clear();
            cartMap.putAll(dao.loadPendingItems(orderId));
            currentPendingOrderId = orderId; // Set mode EDIT

            JOptionPane.showMessageDialog(this, "Pesanan ID " + orderId + " dimuat.");
            refreshCartView();
        }
    }

    private void resetCart() {
        cartMap.clear();
        txtTableInfo.setText("");
        currentPendingOrderId = -1;
        refreshCartView();
        // Reload stok
        ProductDAO pDao = new ProductDAO();
        productList.clear();
        productList.addAll(pDao.getAllProducts());
        applyFilters();
    }

    // --- DIALOG PEMBAYARAN (QRIS / TUNAI) ---
    private void showPaymentDialog(double total) {
        JDialog d = new JDialog(this, "Pembayaran", true);
        d.setSize(480, 600);
        d.setLocationRelativeTo(this);
        d.setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // ATAS
        JPanel topPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        topPanel.setOpaque(false);
        JLabel lblTotal = new JLabel("Total: " + CurrencyUtil.formatRp(total), SwingConstants.CENTER);
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTotal.setForeground(COL_PRIMARY);

        JComboBox<String> cmbPayment = new JComboBox<>(new String[]{"TUNAI", "QRIS", "DEBIT", "TRANSFER"});
        cmbPayment.setFont(new Font("Segoe UI", Font.BOLD, 14));

        JTextField txtTunai = new JTextField();
        txtTunai.setHorizontalAlignment(JTextField.CENTER);
        txtTunai.setFont(new Font("Segoe UI", Font.BOLD, 22));
        txtTunai.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "0");
        txtTunai.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");

        JLabel lblKembali = new JLabel("Kembali: Rp 0", SwingConstants.CENTER);
        lblKembali.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblKembali.setForeground(Color.GRAY);

        topPanel.add(lblTotal);
        topPanel.add(cmbPayment);
        topPanel.add(txtTunai);
        topPanel.add(lblKembali);

        // TENGAH (QUICK MONEY)
        JPanel moneyPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        moneyPanel.setOpaque(false);
        moneyPanel.setBorder(new EmptyBorder(15, 0, 15, 0));
        java.util.function.BiConsumer<String, Double> addMoneyBtn = (label, val) -> {
            JButton btn = new JButton(label);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
            btn.setBackground(new Color(240, 245, 250));
            btn.putClientProperty(FlatClientProperties.STYLE, "arc:15;borderWidth:1;borderColor:#E5E7EB");
            btn.addActionListener(e -> {
                if (txtTunai.isEditable()) txtTunai.setText(String.valueOf((int) val.doubleValue()));
            });
            moneyPanel.add(btn);
        };
        JButton btnUangPas = new JButton("Uang Pas");
        btnUangPas.setBackground(new Color(220, 255, 230));
        btnUangPas.addActionListener(e -> {
            if (txtTunai.isEditable()) txtTunai.setText(String.valueOf((int) total));
        });
        moneyPanel.add(btnUangPas);
        addMoneyBtn.accept("10rb", 10000.0);
        addMoneyBtn.accept("20rb", 20000.0);
        addMoneyBtn.accept("50rb", 50000.0);
        addMoneyBtn.accept("100rb", 100000.0);
        JButton btnClear = new JButton("C");
        btnClear.setBackground(new Color(255, 235, 235));
        btnClear.setForeground(Color.RED);
        btnClear.addActionListener(e -> {
            if (txtTunai.isEditable()) txtTunai.setText("");
        });
        moneyPanel.add(btnClear);

        // BAWAH (PROSES)
        JButton btnPay = new JButton("PROSES BAYAR ➔");
        btnPay.setBackground(COL_PRIMARY);
        btnPay.setForeground(Color.WHITE);
        btnPay.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnPay.setPreferredSize(new Dimension(0, 50));
        btnPay.putClientProperty(FlatClientProperties.STYLE, "arc: 15; borderWidth: 0");

        // Logic UI Change based on Payment
        cmbPayment.addActionListener(e -> {
            if ("QRIS".equals(cmbPayment.getSelectedItem())) {
                txtTunai.setText(String.valueOf((int) total));
                txtTunai.setEditable(false);
                btnPay.setText("TAMPILKAN QRIS 📱");
                btnPay.setBackground(Color.DARK_GRAY);
            } else if ("TUNAI".equals(cmbPayment.getSelectedItem())) {
                txtTunai.setText("");
                txtTunai.setEditable(true);
                btnPay.setText("PROSES BAYAR ➔");
                btnPay.setBackground(COL_PRIMARY);
            } else {
                txtTunai.setText(String.valueOf((int) total));
                txtTunai.setEditable(false);
                btnPay.setText("KONFIRMASI LUNAS ✅");
                btnPay.setBackground(COL_PRIMARY);
            }
        });

        // ACTION LISTENER UTAMA
        btnPay.addActionListener(e -> {
            try {
                String method = (String) cmbPayment.getSelectedItem();
                String valStr = txtTunai.getText().isEmpty() ? "0" : txtTunai.getText();
                double tunai = Double.parseDouble(valStr);

                if ("TUNAI".equals(method) && tunai < total) {
                    JOptionPane.showMessageDialog(d, "Uang kurang!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // QRIS CHECK
                if ("QRIS".equals(method)) {
                    QrisDialog qDialog = new QrisDialog((Frame) SwingUtilities.getWindowAncestor(this), total);
                    qDialog.setVisible(true);
                    if (!qDialog.isPaymentSuccess()) return;
                }

                String type = rbDineIn.isSelected() ? "DINE_IN" : "TAKE_AWAY";
                String table = txtTableInfo.getText();
                OrderDAO dao = new OrderDAO();

                // HAPUS OLD PENDING ORDER SEBELUM SIMPAN NEW PAID ORDER
                if (currentPendingOrderId != -1) dao.deleteOrder(currentPendingOrderId);

                if (dao.saveTransaction(currentUser.getId(), cartMap, total, type, table, method)) {
                    double kembalian = tunai - total;
                    int print = JOptionPane.showConfirmDialog(d, "Berhasil! Kembali: " + CurrencyUtil.formatRp(kembalian) + "\nCetak Struk?", "Sukses", JOptionPane.YES_NO_OPTION);
                    if (print == JOptionPane.YES_OPTION) {
                        com.pos.util.ReceiptPrinter.print(currentUser, new HashMap<>(cartMap), productList, total, tunai, kembalian, type, table, method);
                    }
                    d.dispose();
                    resetCart();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(d, "Error input!");
            }
        });

        txtTunai.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                calc();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                calc();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                calc();
            }

            void calc() {
                try {
                    double v = Double.parseDouble(txtTunai.getText());
                    double k = v - total;
                    lblKembali.setText("Kembali: " + CurrencyUtil.formatRp(k));
                    if (k < 0) lblKembali.setForeground(Color.RED);
                    else lblKembali.setForeground(new Color(0, 160, 80));
                } catch (Exception ex) {
                }
            }
        });

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(moneyPanel, BorderLayout.CENTER);
        mainPanel.add(btnPay, BorderLayout.SOUTH);
        d.add(mainPanel);
        d.setVisible(true);
    }

    private void processCheckout() {
        if (cartMap.isEmpty()) return;
        double total = 0;
        for (Map.Entry<Integer, Integer> e : cartMap.entrySet()) {
            Product p = productList.stream().filter(prod -> prod.getId() == e.getKey()).findFirst().orElse(null);
            if (p != null) total += p.getPrice() * e.getValue();
        }
        showPaymentDialog(total);
    }


    private JPanel setupTopBar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 230, 230)),
                new EmptyBorder(12, 25, 12, 25)
        ));

        // --- BAGIAN KIRI (LOGO & BRAND) ---
        JPanel leftWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        leftWrapper.setOpaque(false);
        
        // 1. Label Brand
        JLabel lblBrand = new JLabel("RESTORAN IKHWAN BERKAH");
        lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 22)); // Font diperbesar sedikit
        lblBrand.setForeground(COL_PRIMARY);
        
        // 2. Pasang Logo (Ukuran 40x40 px)
        ImageIcon brandIcon = loadBrandLogo(40, 40);
        if (brandIcon != null) {
            lblBrand.setIcon(brandIcon);
            lblBrand.setIconTextGap(15); // Jarak antara Logo dan Teks
        }
        
        leftWrapper.add(lblBrand);

        // --- MENU ADMIN (JIKA LOGIN SEBAGAI ADMIN) ---
        if ("admin".equalsIgnoreCase(currentUser.getRole())) {
            // Separator
            JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
            sep.setPreferredSize(new Dimension(1, 30)); // Tinggi separator disesuaikan
            sep.setForeground(Color.LIGHT_GRAY);
            leftWrapper.add(sep);

            // Tombol Dashboard
            JButton btnDashboard = createAdminButton("🏠 Dashboard");
            btnDashboard.setBackground(new Color(230, 240, 255));
            btnDashboard.setForeground(new Color(0, 100, 200));
            btnDashboard.addActionListener(e -> new AdminDashboard().setVisible(true));
            leftWrapper.add(btnDashboard);

            // Tombol Lainnya
            JButton btnMaster = createAdminButton("📦 Master Produk");
            btnMaster.addActionListener(e -> new ManageProductDialog(this).setVisible(true));
            leftWrapper.add(btnMaster);

            JButton btnUser = createAdminButton("👤 Kelola User");
            btnUser.addActionListener(e -> new ManageUserDialog(this).setVisible(true));
            leftWrapper.add(btnUser);

            JButton btnReport = createAdminButton("📊 Laporan");
            btnReport.addActionListener(e -> new SalesReportDialog(this).setVisible(true));
            leftWrapper.add(btnReport);
        }

        // --- BAGIAN KANAN (SEARCH & LOGOUT) ---
        JPanel rightWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightWrapper.setOpaque(false);
        
        txtSearch = new JTextField(20);
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari menu...");
        txtSearch.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 5, 10, 5, 10; borderWidth: 1; borderColor: #E5E7EB");
        txtSearch.setPreferredSize(new Dimension(200, 35));
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateSearch(); }
            public void removeUpdate(DocumentEvent e) { updateSearch(); }
            public void changedUpdate(DocumentEvent e) { updateSearch(); }
            private void updateSearch() { searchQuery = txtSearch.getText().toLowerCase(); applyFilters(); }
        });

        JButton btnSettlement = new JButton("Tutup Kasir");
        btnSettlement.setBackground(new Color(255, 235, 235));
        btnSettlement.setForeground(new Color(220, 53, 69));
        btnSettlement.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnSettlement.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0; margin: 5,15,5,15");
        btnSettlement.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btnSettlement.addActionListener(e -> {
            new SettlementDialog(this, currentUser).setVisible(true);
        });

        rightWrapper.add(txtSearch);
        rightWrapper.add(btnSettlement);
        
        panel.add(leftWrapper, BorderLayout.WEST);
        panel.add(rightWrapper, BorderLayout.EAST);
        return panel;
    }

    // --- HELPER METHODS ---
    private JButton createAdminButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(new Color(80, 80, 80));
        btn.setBackground(new Color(245, 247, 250));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 1; borderColor: #E5E7EB; margin: 4,10,4,10");
        return btn;
    }

    private JPanel setupCategoryPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 0, 15, 0));
        String[] categories = {"Semua", "Makanan Berat", "Minuman", "Snack"};
        for (String cat : categories) {
            JButton btn = new JButton(cat);
            btn.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 6,18,6,18; borderWidth: 1; borderColor: #E5E7EB; background: #FFFFFF; focusWidth: 0");
            btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> {
                setActiveCategoryButton(btn);
                currentCategory = cat;
                applyFilters();
            });
            panel.add(btn);
            if ("Semua".equals(cat)) setActiveCategoryButton(btn);
        }
        return panel;
    }

    private void setActiveCategoryButton(JButton btn) {
        if (selectedCategoryButton != null) {
            selectedCategoryButton.setBackground(Color.WHITE);
            selectedCategoryButton.setForeground(Color.GRAY);
            selectedCategoryButton.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 6,18,6,18; borderWidth: 1; borderColor: #E5E7EB; background: #FFFFFF");
        }
        selectedCategoryButton = btn;
        selectedCategoryButton.setBackground(COL_PRIMARY);
        selectedCategoryButton.setForeground(Color.WHITE);
        selectedCategoryButton.putClientProperty(FlatClientProperties.STYLE, "arc: 999; margin: 6,18,6,18; borderWidth: 0; background: #00A050");
    }

    private void applyFilters() {
        filteredList = productList.stream().filter(p -> {
            boolean matchCat = currentCategory.equals("Semua") || p.getCategory().equalsIgnoreCase(currentCategory);
            boolean matchSearch = p.getName().toLowerCase().contains(searchQuery);
            return matchCat && matchSearch;
        }).collect(Collectors.toList());
        menuPanel.removeAll();
        if (filteredList.isEmpty()) {
            JLabel empty = new JLabel("Tidak ditemukan");
            empty.setFont(new Font("Segoe UI", Font.BOLD, 14));
            menuPanel.add(empty);
        } else {
            for (Product p : filteredList) menuPanel.add(createProductCard(p));
        }
        menuPanel.revalidate();
        menuPanel.repaint();
    }


    private JPanel createProductCard(Product p) {
    // Runnable Aksi Tambah
    Runnable doAdd = () -> {
        updateCart(p, 1);
    };

    // Runnable Aksi Kurang
    Runnable doMin = () -> {
        updateCart(p, -1);
    };

    // Supplier untuk ambil Qty realtime
    java.util.function.Supplier<Integer> getQty = () -> {
        return cartMap.getOrDefault(p.getId(), 0);
    };

    // Return Modern Card
    return new ModernProductCard(p, doAdd, doMin, getQty);
}

    private void updateCart(Product p, int change) {
        int currentQty = cartMap.getOrDefault(p.getId(), 0);
        int newQty = currentQty + change;
        if (change > 0 && newQty > p.getStock()) {
            JOptionPane.showMessageDialog(this, "Stok tidak cukup!", "Info", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (newQty <= 0) cartMap.remove(p.getId());
        else cartMap.put(p.getId(), newQty);
        refreshCartView();
    }

    private JPanel createCartItem(Product p, int qty, double subtotal) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 75));
        panel.putClientProperty(FlatClientProperties.STYLE, "arc: 12; border: 1,1,1,1, #F3F4F6, 1, 12; background: #FFFFFF");
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        left.setBorder(new EmptyBorder(10, 15, 10, 10));
        left.add(new JLabel(p.getName()) {{
            setFont(new Font("Segoe UI", Font.BOLD, 13));
        }});
        left.add(new JLabel(qty + " x " + CurrencyUtil.formatRp(p.getPrice())) {{
            setForeground(Color.GRAY);
        }});
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(10, 0, 10, 15));
        right.add(new JLabel(CurrencyUtil.formatRp(subtotal)) {{
            setForeground(COL_PRIMARY);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setHorizontalAlignment(SwingConstants.RIGHT);
        }}, BorderLayout.CENTER);
        JButton del = new JButton("×");
        del.setBorder(null);
        del.setContentAreaFilled(false);
        del.setForeground(Color.GRAY);
        del.setFont(new Font("Arial", Font.BOLD, 18));
        del.setCursor(new Cursor(Cursor.HAND_CURSOR));
        del.addActionListener(e -> {
            cartMap.remove(p.getId());
            refreshCartView();
            applyFilters();
        });
        right.add(del, BorderLayout.EAST);
        panel.add(left, BorderLayout.CENTER);
        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    // --- REFRESH CART VIEW ---
    private void refreshCartView() {
        cartContainer.removeAll();
        double grandTotal = 0;

        if (cartMap.isEmpty()) {
            JLabel empty = new JLabel("<html><center>Keranjang Kosong</center></html>", SwingConstants.CENTER);
            empty.setFont(new Font("Segoe UI", Font.BOLD, 14));
            empty.setForeground(Color.GRAY);
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);

            cartContainer.add(Box.createVerticalStrut(50));
            cartContainer.add(empty);
        } else {
            for (Map.Entry<Integer, Integer> entry : cartMap.entrySet()) {
                Product p = productList.stream()
                        .filter(prod -> prod.getId() == entry.getKey())
                        .findFirst()
                        .orElse(null);

                if (p != null) {
                    double subtotal = p.getPrice() * entry.getValue();
                    grandTotal += subtotal;
                    cartContainer.add(createCartItem(p, entry.getValue(), subtotal));
                    cartContainer.add(Box.createVerticalStrut(10));
                }
            }
        }
        totalLabel.setText(CurrencyUtil.formatRp(grandTotal));
        cartContainer.revalidate();
        cartContainer.repaint();
    }

    // --- UTILS ---

    private Icon createAvatarIcon(String name, int size) {
        BufferedImage img = new BufferedImage(size, size, 2);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Background Lingkaran
        g.setColor(new Color(220, 245, 230));
        g.fillOval(0, 0, size, size);
        
        g.setColor(COL_PRIMARY);
        g.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
        
        // --- PERBAIKAN DI SINI ---
        String s;
        if (name == null || name.trim().isEmpty()) {
            s = "?"; // Jika nama kosong, pakai tanda tanya
        } else {
            s = name.substring(0, 1).toUpperCase(); // Ambil huruf pertama
        }
        // -------------------------
        
        g.drawString(s, (size - g.getFontMetrics().stringWidth(s)) / 2, (size + g.getFontMetrics().getAscent()) / 2 - 2);
        g.dispose();
        return new ImageIcon(img);
    }

    private Icon createDefaultProductIcon(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, 2);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, w, h);
        g.setColor(Color.LIGHT_GRAY);
        g.drawRect(w / 2 - 20, h / 2 - 20, 40, 40);
        g.dispose();
        return new ImageIcon(img);
    }

    private JButton createCircleButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setPreferredSize(new Dimension(32, 32));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("Arial", Font.BOLD, 16));
        b.putClientProperty(FlatClientProperties.STYLE, "arc:999;borderWidth:0;focusWidth:0");
        return b;
    }

    // --- WRAP LAYOUT (Inner Class) ---
    public static class WrapLayout extends FlowLayout {
        public WrapLayout(int align, int hgap, int vgap) {
            super(align, hgap, vgap);
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension dim = layoutSize(target, false);
            dim.width -= (getHgap() + 1);
            return dim;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getWidth();
                if (targetWidth <= 0) targetWidth = Integer.MAX_VALUE;
                int hgap = getHgap();
                int vgap = getVgap();
                Insets insets = target.getInsets();
                int maxWidth = targetWidth - (insets.left + insets.right + hgap * 2);
                int x = 0;
                int y = insets.top + vgap;
                int rowHeight = 0;
                Dimension dim = new Dimension(0, 0);
                for (int i = 0; i < target.getComponentCount(); i++) {
                    Component m = target.getComponent(i);
                    if (!m.isVisible()) continue;
                    Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                    if (x == 0 || (x + d.width) <= maxWidth) {
                        if (x > 0) x += hgap;
                        x += d.width;
                        rowHeight = Math.max(rowHeight, d.height);
                    } else {
                        dim.width = Math.max(dim.width, x);
                        dim.height += rowHeight + vgap;
                        x = d.width;
                        rowHeight = d.height;
                    }
                }
                dim.width = Math.max(dim.width, x);
                dim.height += rowHeight + insets.bottom + vgap;
                return dim;
            }
        }
    }

    // --- HELPER LOAD LOGO ---
    private ImageIcon loadBrandLogo(int width, int height) {
        try {
            // 1. Coba load dari folder project (saat develop di IDE)
            File f = new File("images/logo.png");
            if (f.exists()) {
                ImageIcon icon = new ImageIcon(f.getAbsolutePath());
                Image img = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
                return new ImageIcon(img);
            }
            
            // 2. Coba load dari resource (saat sudah jadi JAR)
            java.net.URL imgUrl = getClass().getResource("/images/logo.png");
            if (imgUrl != null) {
                ImageIcon icon = new ImageIcon(imgUrl);
                Image img = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
                return new ImageIcon(img);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null; // Return null jika logo tidak ditemukan
    }
}