package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.pos.model.Product;
import com.pos.util.CurrencyUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class ModernProductCard extends JPanel {

    private final Product product;
    private final Runnable onAdd;
    private final Runnable onMin;
    private final java.util.function.Supplier<Integer> qtySupplier;

    // Animasi State
    private boolean isHover = false;
    private float animProgress = 0f;
    private Timer animTimer;

    // Warna
    private final Color COL_SHADOW = new Color(0, 0, 0, 30);
    private final Color COL_HOVER_SHADOW = new Color(0, 160, 80, 80); // Hijau transparan

    public ModernProductCard(Product product, Runnable onAdd, Runnable onMin, java.util.function.Supplier<Integer> qtySupplier) {
        this.product = product;
        this.onAdd = onAdd;
        this.onMin = onMin;
        this.qtySupplier = qtySupplier;

        setPreferredSize(new Dimension(190, 260));
        setBackground(Color.WHITE);
        setOpaque(false); // Penting untuk custom painting
        setLayout(new BorderLayout());
        
        // Setup Timer Animasi Smooth
        animTimer = new Timer(10, e -> {
            if (isHover) {
                animProgress += 0.1f;
                if (animProgress > 1f) { animProgress = 1f; animTimer.stop(); }
            } else {
                animProgress -= 0.1f;
                if (animProgress < 0f) { animProgress = 0f; animTimer.stop(); }
            }
            repaint();
        });

        initUI();
        
        // Event Listener untuk Hover
        addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                isHover = true;
                animTimer.start();
                setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            public void mouseExited(MouseEvent e) {
                isHover = false;
                animTimer.start();
                setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        
        // Animasi Lift (Naik ke atas sedikit)
        int liftY = (int) (5 * animProgress); 
        
        // Gambar Bayangan (Menebal saat hover)
        int shadowSize = 10;
        if (animProgress > 0) {
            g2.setColor(interpolateColor(COL_SHADOW, COL_HOVER_SHADOW, animProgress));
        } else {
            g2.setColor(COL_SHADOW);
        }
        g2.fillRoundRect(5, 5 + shadowSize - liftY, w - 10, h - 15, 20, 20);

        // Gambar Card Background
        g2.setColor(getBackground());
        g2.fillRoundRect(5, 5 - liftY, w - 10, h - 15, 20, 20);

        g2.dispose();
        
        // Geser komponen anak (Label, Button) mengikuti animasi
        // Teknik: Translate graphics saat paintChildren dipanggil swing secara internal
        // Tapi untuk simplifikasi Swing, kita mainkan painting background saja dulu.
    }

    private Color interpolateColor(Color c1, Color c2, float ratio) {
        int r = (int) (c1.getRed() + ratio * (c2.getRed() - c1.getRed()));
        int g = (int) (c1.getGreen() + ratio * (c2.getGreen() - c1.getGreen()));
        int b = (int) (c1.getBlue() + ratio * (c2.getBlue() - c1.getBlue()));
        int a = (int) (c1.getAlpha() + ratio * (c2.getAlpha() - c1.getAlpha()));
        return new Color(r, g, b, a);
    }

    private void initUI() {
        // CONTENT PANEL (Agar tidak tertutup shadow border)
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(10, 15, 15, 15));

        // 1. GAMBAR
        JLabel imgLabel = new JLabel();
        imgLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imgLabel.setPreferredSize(new Dimension(160, 110));
        
        // Load Gambar Async/Safe
        try {
            File f = new File("images/" + product.getImage());
            if (f.exists()) {
                BufferedImage img = ImageIO.read(f);
                Image scaled = img.getScaledInstance(150, 100, Image.SCALE_SMOOTH);
                imgLabel.setIcon(new ImageIcon(scaled));
            } else {
                imgLabel.setText("No Image");
            }
        } catch(Exception e) {}
        
        content.add(imgLabel, BorderLayout.NORTH);

        // 2. INFO (Nama & Harga)
        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        infoPanel.setOpaque(false);
        
        JLabel nameLbl = new JLabel(product.getName());
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        
        JLabel priceLbl = new JLabel(CurrencyUtil.formatRp(product.getPrice()));
        priceLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        priceLbl.setForeground(new Color(0, 160, 80));
        
        infoPanel.add(nameLbl);
        infoPanel.add(priceLbl);
        content.add(infoPanel, BorderLayout.CENTER);

        // 3. ACTION (Tombol + -)
        JPanel actPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actPanel.setOpaque(false);
        
        JButton btnMin = createRoundButton("-", new Color(240, 240, 240), Color.BLACK);
        JButton btnAdd = createRoundButton("+", new Color(0, 160, 80), Color.WHITE);
        
        JLabel lblQty = new JLabel("", SwingConstants.CENTER);
        lblQty.setPreferredSize(new Dimension(20, 30));
        lblQty.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Update Qty Awal
        int q = qtySupplier.get();
        lblQty.setText(q > 0 ? String.valueOf(q) : "");

        btnMin.addActionListener(e -> {
            onMin.run();
            int cur = qtySupplier.get();
            lblQty.setText(cur > 0 ? String.valueOf(cur) : "");
            repaint();
        });
        
        btnAdd.addActionListener(e -> {
            if (product.getStock() > 0) {
                onAdd.run();
                lblQty.setText(String.valueOf(qtySupplier.get()));
                repaint();
            }
        });

        if (product.getStock() <= 0) {
            btnAdd.setEnabled(false);
            btnAdd.setBackground(Color.LIGHT_GRAY);
            nameLbl.setForeground(Color.GRAY);
            priceLbl.setText("HABIS");
            priceLbl.setForeground(Color.RED);
        }

        actPanel.add(btnMin);
        actPanel.add(lblQty);
        actPanel.add(btnAdd);
        
        content.add(actPanel, BorderLayout.SOUTH);
        
        // Tambahkan spacer transparan agar card tidak mepet border saat dipaint
        setBorder(new EmptyBorder(5,5,10,5)); 
        add(content, BorderLayout.CENTER);
    }

    private JButton createRoundButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setPreferredSize(new Dimension(32, 32));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("Arial", Font.BOLD, 16));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.putClientProperty(FlatClientProperties.STYLE, "arc: 999; borderWidth: 0; focusWidth: 0");
        return b;
    }
}