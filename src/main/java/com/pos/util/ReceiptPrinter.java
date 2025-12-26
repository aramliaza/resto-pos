package com.pos.util;

import com.pos.model.Product;
import com.pos.model.User;

import java.awt.*;
import java.awt.print.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class ReceiptPrinter implements Printable {

    private final User cashier;
    private final Map<Integer, Integer> cartMap;
    private final List<Product> productList;
    private final double totalAmount;
    private final double cash;
    private final double change;
    
    // Data Baru
    private final String orderType;     // DINE_IN atau TAKE_AWAY
    private final String tableInfo;     // Nomor Meja atau Nama
    private final String paymentMethod; // TUNAI, QRIS, dll
    
    // Config Toko
    private final String storeName = "RESTORAN IKHWAN";
    private final String storeAddress = "Jl. Berkah No. 99, Tangerang";

    // Constructor Update
    public ReceiptPrinter(User cashier, Map<Integer, Integer> cartMap, List<Product> productList, 
                          double total, double cash, double change,
                          String orderType, String tableInfo, String paymentMethod) {
        this.cashier = cashier;
        this.cartMap = cartMap;
        this.productList = productList;
        this.totalAmount = total;
        this.cash = cash;
        this.change = change;
        this.orderType = orderType;
        this.tableInfo = tableInfo;
        this.paymentMethod = paymentMethod;
    }

    // Static Method Update (Dipanggil dari CashierDashboard)
    public static void print(User cashier, Map<Integer, Integer> cartMap, List<Product> pList, 
                             double total, double cash, double change,
                             String orderType, String tableInfo, String paymentMethod) {
        
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(new ReceiptPrinter(cashier, cartMap, pList, total, cash, change, orderType, tableInfo, paymentMethod));
        
        // Hilangkan job.printDialog() jika ingin langsung cetak ke default printer tanpa tanya
        boolean doPrint = job.printDialog(); 
        
        if (doPrint) {
            try {
                job.print();
            } catch (PrinterException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
        if (pageIndex > 0) return NO_SUCH_PAGE;

        Graphics2D g2d = (Graphics2D) graphics;
        g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

        // Konfigurasi Layout
        int y = 20; 
        int yShift = 12; // Jarak antar baris diperpadat sedikit
        
        // Font Monospaced agar karakter lurus
        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        
        // 1. HEADER
        drawCenteredString(g2d, storeName, 200, y); y += yShift;
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
        drawCenteredString(g2d, storeAddress, 200, y); y += yShift * 2;
        
        // 2. INFO TRANSAKSI
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
        g2d.drawString("Tgl     : " + new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()), 5, y); y += yShift;
        g2d.drawString("Kasir   : " + cashier.getFullname(), 5, y); y += yShift;
        
        // Tampilkan Tipe Pesanan
        String tipeStr = "DINE_IN".equalsIgnoreCase(orderType) ? "Makan Ditempat" : "Dibungkus";
        g2d.drawString("Tipe    : " + tipeStr, 5, y); y += yShift;
        
        // Tampilkan Meja / Nama
        String labelInfo = "DINE_IN".equalsIgnoreCase(orderType) ? "Meja    : " : "Nama    : ";
        g2d.drawString(labelInfo + tableInfo, 5, y); y += yShift;
        
        g2d.drawString("---------------------------------------", 5, y); y += yShift;

        // 3. DAFTAR ITEM
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
        
        for (Map.Entry<Integer, Integer> entry : cartMap.entrySet()) {
            Product p = productList.stream().filter(prod -> prod.getId() == entry.getKey()).findFirst().orElse(null);
            if (p != null) {
                String name = p.getName();
                int qty = entry.getValue();
                double price = p.getPrice();
                double subtotal = price * qty;

                // Nama Produk (Potong jika kepanjangan > 22 karakter)
                if (name.length() > 22) name = name.substring(0, 22);
                
                g2d.drawString(name, 5, y); y += yShift;
                
                // Qty x Harga ....... Subtotal
                // Format: 2 x 15000 ....... 30000
                g2d.drawString(" " + qty + " x " + (int)price, 5, y); 
                
                // Rata Kanan Subtotal
                String subStr = String.valueOf((int)subtotal);
                drawRightAligned(g2d, subStr, y);
                y += yShift;
            }
        }

        g2d.drawString("---------------------------------------", 5, y); y += yShift;

        // 4. TOTAL & PEMBAYARAN
        g2d.setFont(new Font("Monospaced", Font.BOLD, 10));
        
        drawRightAligned(g2d, "Total : " + (int)totalAmount, y); y += yShift;
        
        // Tampilkan Metode Bayar
        drawRightAligned(g2d, "Bayar (" + paymentMethod + ") : " + (int)cash, y); y += yShift;
        
        // Hanya tampilkan kembali jika TUNAI
        if ("TUNAI".equalsIgnoreCase(paymentMethod)) {
            drawRightAligned(g2d, "Kembali : " + (int)change, y); y += yShift;
        }

        y += yShift;

        // 5. FOOTER
        g2d.setFont(new Font("Monospaced", Font.ITALIC, 8));
        drawCenteredString(g2d, "* Terima Kasih *", 200, y); y += yShift;
        drawCenteredString(g2d, "Barang yg dibeli tidak dpt ditukar", 200, y);

        return PAGE_EXISTS;
    }
    
    // Helper: Rata Tengah
    private void drawCenteredString(Graphics g, String text, int width, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        // Offset 10px dari margin kiri
        g.drawString(text, x + 10, y);
    }
    
    // Helper: Rata Kanan (Asumsi lebar kertas 58mm ~ 190px area cetak)
    private void drawRightAligned(Graphics g, String text, int y) {
        FontMetrics metrics = g.getFontMetrics();
        // 190 adalah batas kanan aman untuk kertas thermal kecil
        int x = 190 - metrics.stringWidth(text); 
        g.drawString(text, x, y);
    }
}