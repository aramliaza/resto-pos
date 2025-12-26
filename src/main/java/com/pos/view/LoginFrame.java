package com.pos.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import com.pos.dao.UserDAO;
import com.pos.model.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.net.URL;

public class LoginFrame extends JFrame {

    // --- CONFIG & ANIMATION STATE ---
    private static final long ANIM_DURATION = 1000; 
    private long startTime = -1;
    
    // Info Panel Animation
    private boolean isInfoOpen = false;
    private float infoProgress = 0f; 
    private Timer renderTimer; 

    // --- ASSETS & BUFFER ---
    private BufferedImage bgCache; 
    private Image logoImage;

    // --- COMPONENTS ---
    private JTextField userField;
    private JPasswordField passField;
    private JButton btnLogin;
    private JButton btnViewMore;
    private JPanel mainContainer;
    
    // --- MODERN COLORS ---
    private final Color COL_BG_START = new Color(21, 57, 43); // Dark Green
    private final Color COL_BG_END   = new Color(10, 30, 20); // Darker Green
    private final Color COL_CARD_BG  = Color.WHITE;
    private final Color COL_PRIMARY  = new Color(0, 160, 80); // Restoran Green
    private final Color COL_TEXT_H   = new Color(40, 40, 40);
    private final Color COL_TEXT_P   = new Color(100, 100, 100);

    public LoginFrame() {
        // Setup FlatLaf agar komponen terlihat modern (Rounded)
        try { UIManager.setLookAndFeel(new FlatLightLaf()); } catch(Exception ex) {}

        setTitle("Restoran Ikhwan Berkah");
        setSize(1050, 650); 
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); 
        setUndecorated(true); // Modern: Hilangkan border window bawaan OS
        setBackground(new Color(0,0,0,0)); // Transparan untuk rounded window
        
        loadLogo();
        initUI();

        // Start Animation Loop
        renderTimer = new Timer(15, e -> updateLoop());
        renderTimer.start();
    }

    private void loadLogo() {
        try {
            URL imgUrl = getClass().getResource("/images/logo.png");
            if (imgUrl == null) imgUrl = new java.io.File("images/logo.png").toURI().toURL();
            if (imgUrl != null) {
                ImageIcon icon = new ImageIcon(imgUrl);
                logoImage = icon.getImage().getScaledInstance(120, 120, Image.SCALE_SMOOTH);
            }
        } catch (Exception e) { /* Ignore */ }
    }

    private void updateLoop() {
        if (startTime == -1) startTime = System.nanoTime();

        // Smooth Animation Logic
        if (isInfoOpen) infoProgress += 0.08f; 
        else infoProgress -= 0.08f;
        
        if (infoProgress > 1.0f) infoProgress = 1.0f;
        if (infoProgress < 0.0f) infoProgress = 0.0f;

        mainContainer.repaint();
    }

    private float getIntroProgress() {
        long now = System.nanoTime();
        long elapsed = (startTime == -1) ? 0 : (now - startTime) / 1000000;
        float t = (float) elapsed / ANIM_DURATION;
        if (t > 1.0f) return 1.0f;
        return 1 - (float) Math.pow(1 - t, 4); // Ease Out Quart
    }

    private float easeOut(float x) {
        return 1 - (float) Math.pow(1 - x, 4);
    }

    private void initUI() {
        mainContainer = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                
                int w = getWidth();
                int h = getHeight();

                // 1. DRAW BACKGROUND (Cached)
                if (bgCache == null || bgCache.getWidth() != w || bgCache.getHeight() != h) {
                    createBackgroundCache(w, h);
                }
                g2.drawImage(bgCache, 0, 0, null);

                float animVal = getIntroProgress();

                // Ukuran Kartu Login
                int cardW = 800;
                int cardH = 480;
                int cardX = (w - cardW) / 2;
                
                // Animasi Slide Up Intro
                int startY = h; 
                int targetY = (h - cardH) / 2;
                int cardY = (int) (startY - ((startY - targetY) * animVal));

                // 2. SHADOW (Bayangan Halus)
                g2.setColor(new Color(0, 0, 0, 80));
                g2.fillRoundRect(cardX + 10, cardY + 15, cardW - 20, cardH - 10, 40, 40);

                // 3. CARD BACKGROUND (Putih Bersih)
                g2.setColor(COL_CARD_BG);
                g2.fillRoundRect(cardX, cardY, cardW, cardH, 30, 30);

                // 4. PANEL KIRI (Visual & Branding)
                drawLeftPanel(g2, cardX, cardY, 360, cardH);

                // 5. WINDOW CONTROLS (Close Button Custom)
                drawWindowControls(g2, w, cardY);

                // Update posisi komponen input agar mengikuti animasi kartu
                repositionComponents(cardX, cardY);
            }
        };
        mainContainer.setLayout(null);
        setContentPane(mainContainer);

        setupComponents();
        
        // Handle Resize
        mainContainer.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                bgCache = null; 
                mainContainer.repaint();
            }
        });
        
        // Drag Window Logic (Karena undecorated)
        MouseAdapter ma = new MouseAdapter() {
            int lastX, lastY;
            public void mousePressed(MouseEvent e) { lastX = e.getXOnScreen(); lastY = e.getYOnScreen(); }
            public void mouseDragged(MouseEvent e) {
                int x = e.getXOnScreen(); int y = e.getYOnScreen();
                setLocation(getLocation().x + (x - lastX), getLocation().y + (y - lastY));
                lastX = x; lastY = y;
            }
            public void mouseClicked(MouseEvent e) {
                // Logic Close Button di pojok kanan atas
                if(e.getX() > getWidth() - 40 && e.getY() < 40) System.exit(0);
            }
        };
        mainContainer.addMouseListener(ma);
        mainContainer.addMouseMotionListener(ma);
    }

    private void createBackgroundCache(int w, int h) {
        bgCache = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = bgCache.createGraphics();
        
        // Gradient Background Modern
        GradientPaint gp = new GradientPaint(0, 0, COL_BG_START, w, h, COL_BG_END);
        g2.setPaint(gp);
        g2.fillRect(0, 0, w, h);
        
        // Pattern Dots Halus
        g2.setColor(new Color(255, 255, 255, 15)); 
        for(int i=0; i<w; i+=30) { 
            for(int j=0; j<h; j+=30) g2.fillOval(i, j, 2, 2);
        }
        g2.dispose();
    }

    private void drawLeftPanel(Graphics2D g2, int x, int y, int w, int h) {
        // Clip Area agar rounded hanya di kiri
        Area cardShape = new Area(new RoundRectangle2D.Float(x, y, 800, h, 30, 30));
        Area leftBox = new Area(new Rectangle(x, y, w, h));
        cardShape.intersect(leftBox);
        
        Shape oldClip = g2.getClip();
        g2.setClip(cardShape);

        // Gradient Hijau Brand
        GradientPaint gp = new GradientPaint(x, y, new Color(40, 190, 110), x + w, y + h, new Color(10, 80, 50));
        g2.setPaint(gp);
        g2.fillRect(x, y, w, h);

        // Pattern Garis Abstrak
        g2.setColor(new Color(255,255,255, 25));
        g2.setStroke(new BasicStroke(3f));
        g2.drawLine(x - 50, y + h, x + w + 50, y - 50);
        g2.drawLine(x - 50, y + h - 100, x + w + 50, y - 150);

        // Logo & Teks
        int centerX = x + (w / 2);
        
        if (logoImage != null) {
            g2.drawImage(logoImage, centerX - 60, y + 80, null);
        } else {
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 70));
            g2.drawString("🥗", centerX - 35, y + 160);
        }

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 26));
        drawCenteredText(g2, "RESTO IKHWAN BERKAH", centerX, y + 230);
        
        g2.setColor(new Color(220, 255, 230));
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        drawCenteredText(g2, "Sistem Kasir & Manajemen Restoran", centerX, y + 260);

        // INFO PANEL (ANIMASI SLIDE UP)
        float val = easeOut(infoProgress);
        if (val > 0.01f) {
            int panelH = (int)(h * 0.7);
            int curY = (y + h) - (int)(panelH * val);
            
            g2.setColor(new Color(255, 255, 255, 240));
            g2.fillRoundRect(x + 20, curY, w - 40, panelH + 20, 20, 20);
            
            // Text Info
            int txtY = curY + 40;
            g2.setColor(COL_PRIMARY);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
            g2.drawString("Tentang Aplikasi", x + 40, txtY);
            
            g2.setColor(Color.DARK_GRAY);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 13));
String[] info = {
    "Ikhwan Berkah POS",
    "",
    "Mahasiswa:",
    "• AMALIA AZZAHRA ",
    "• DENI SETIAWAN",
    "• MUHAMMAD IKHWAN"
};

            for(int i=0; i<info.length; i++) {
                g2.drawString(info[i], x + 40, txtY + 30 + (i*20));
            }
        }

        g2.setClip(oldClip);
    }
    
    private void drawWindowControls(Graphics2D g2, int w, int startY) {
        // Tombol Close Merah (Custom Paint)
        int btnX = w - 35;
        int btnY = 15;
        g2.setColor(new Color(255, 80, 80));
        g2.fillOval(btnX, btnY, 16, 16);
        g2.setColor(new Color(150, 0, 0));
        g2.setFont(new Font("Arial", Font.BOLD, 10));
        g2.drawString("X", btnX + 4, btnY + 12);
    }

    private void repositionComponents(int cardX, int cardY) {
        int formX = cardX + 360; // Mulai setelah panel kiri
        int formW = 800 - 360;   // Sisa lebar
        int centerX = formX + (formW / 2);
        
        int startY = cardY + 80;

        // Label Header
        for(Component c : mainContainer.getComponents()) {
            if(c instanceof JLabel) {
                JLabel l = (JLabel)c;
                if(l.getText().startsWith("Selamat")) l.setBounds(formX, startY, formW, 30);
                if(l.getText().startsWith("Silakan")) l.setBounds(formX, startY + 30, formW, 20);
            }
        }

        int inputW = 320;
        int inputX = centerX - (inputW / 2);

        userField.setBounds(inputX, startY + 80, inputW, 45);
        passField.setBounds(inputX, startY + 140, inputW, 45);
        btnLogin.setBounds(inputX, startY + 210, inputW, 45);
        
        btnViewMore.setBounds(cardX + 90, cardY + 400, 180, 35); // Tombol Info di Panel Kiri
    }

    private void setupComponents() {
        // 1. Header Text Right Panel
        JLabel lblTitle = new JLabel("Selamat Datang", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblTitle.setForeground(COL_TEXT_H);
        mainContainer.add(lblTitle);

        JLabel lblSub = new JLabel("Kelola transaksi, pesanan, dan laporan restoran Anda", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblSub.setForeground(COL_TEXT_P);
        mainContainer.add(lblSub);

        // 2. Input Fields (Modern FlatLaf Style)
        userField = new JTextField();
        userField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan Username");
        userField.putClientProperty(FlatClientProperties.STYLE, "arc: 15; margin: 5,10,5,10; borderWidth: 1; borderColor: #E0E0E0; focusWidth: 1");
        userField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        mainContainer.add(userField);

        passField = new JPasswordField();
        passField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan Password");
        passField.putClientProperty(FlatClientProperties.STYLE, "arc: 15; margin: 5,10,5,10; showRevealButton: true; borderWidth: 1; borderColor: #E0E0E0; focusWidth: 1");
        passField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        // Submit on Enter
        passField.addActionListener(e -> processLogin());
        mainContainer.add(passField);

        // 3. Button Login
        btnLogin = new JButton("Masuk");
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnLogin.setBackground(COL_PRIMARY);
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.putClientProperty(FlatClientProperties.STYLE, "arc: 15; borderWidth: 0; shadowWidth: 0");
        btnLogin.addActionListener(e -> processLogin());
        mainContainer.add(btnLogin);

        // 4. Button Info (Ghost Button)
        btnViewMore = new JButton("Tentang Aplikasi");
        btnViewMore.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnViewMore.setForeground(Color.WHITE);
        btnViewMore.setContentAreaFilled(false);
        btnViewMore.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnViewMore.setBorder(new javax.swing.border.LineBorder(Color.WHITE, 1, true));
        btnViewMore.addActionListener(e -> {
            isInfoOpen = !isInfoOpen;
            btnViewMore.setText(isInfoOpen ? "Tutup Info" : "Tentang Aplikasi");
        });
        mainContainer.add(btnViewMore);
    }


    private void processLogin() {
        String user = userField.getText().trim(); // .trim() menghapus spasi di awal/akhir
        String pass = new String(passField.getPassword()).trim();
        
        // --- 1. VALIDASI INPUT KOSONG (BUG FIX) ---
        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Username dan Password tidak boleh kosong!", 
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return; // STOP! Jangan lanjut ke database
        }

        // Animasi Loading
        btnLogin.setText("Memeriksa...");
        btnLogin.setEnabled(false);
        
        new Thread(() -> {
            try { Thread.sleep(500); } catch(Exception e){} 
            
            UserDAO dao = new UserDAO();
            User loggedUser = dao.login(user, pass); // Cek ke database

            SwingUtilities.invokeLater(() -> {
                // --- 2. VALIDASI HASIL DATABASE ---
                if (loggedUser != null && loggedUser.getId() > 0) { // Pastikan User Valid
                    renderTimer.stop();
                    dispose();
                    new CashierDashboard(loggedUser).setVisible(true);
                } else {
                    // Login Gagal
                    btnLogin.setText("Masuk Dashboard");
                    btnLogin.setEnabled(true);
                    JOptionPane.showMessageDialog(this, 
                        "Username atau Password Salah!", 
                        "Login Gagal", JOptionPane.ERROR_MESSAGE);
                }
            });
        }).start();
    }

    private void drawCenteredText(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int tx = x - (metrics.stringWidth(text) / 2);
        g.drawString(text, tx, y);
    }
}