package com.pos.util;

import com.pos.model.Product;
import com.pos.model.User;

import java.awt.*;
import java.awt.print.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.List;

public class KitchenPrinter implements Printable {

    private final User cashier;
    private final Map<Integer, Integer> cartMap;
    private final List<Product> productList;
    private final String orderType;
    private final String tableInfo;

    public KitchenPrinter(User cashier, Map<Integer, Integer> cartMap, List<Product> productList, String orderType, String tableInfo) {
        this.cashier = cashier;
        this.cartMap = cartMap;
        this.productList = productList;
        this.orderType = orderType;
        this.tableInfo = tableInfo;
    }

    public static void print(User cashier, Map<Integer, Integer> cartMap, List<Product> pList, String orderType, String tableInfo) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(new KitchenPrinter(cashier, cartMap, pList, orderType, tableInfo));
        boolean doPrint = job.printDialog(); // Di real production, ini biasanya di-skip (otomatis print)
        if (doPrint) {
            try { job.print(); } catch (PrinterException e) { e.printStackTrace(); }
        }
    }

    @Override
    public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
        if (pageIndex > 0) return NO_SUCH_PAGE;

        Graphics2D g2d = (Graphics2D) graphics;
        g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

        int y = 20;
        
        // 1. HEADER BESAR (ORDER BARU)
        g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
        drawCenteredString(g2d, "=== ORDER DAPUR ===", 200, y); y += 20;
        
        // 2. TIPE & MEJA (SANGAT PENTING UTK KOKI)
        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        String typeLabel = "DINE_IN".equals(orderType) ? "MAKAN SINI" : "BUNGKUS";
        g2d.drawString(typeLabel, 10, y); y += 15;
        
        g2d.setFont(new Font("Monospaced", Font.BOLD, 16)); // Font Besar
        g2d.drawString(tableInfo, 10, y); y += 20;
        
        // Info Waktu & Kasir
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 9));
        g2d.drawString("Jam: " + new SimpleDateFormat("HH:mm").format(new Date()), 10, y); 
        g2d.drawString(" | Kasir: " + cashier.getFullname(), 80, y); y += 15;
        
        g2d.drawLine(10, y, 190, y); y += 15;

        // 3. DAFTAR ITEM (Hanya Nama & Qty)
        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        
        for (Map.Entry<Integer, Integer> entry : cartMap.entrySet()) {
            Product p = productList.stream().filter(prod -> prod.getId() == entry.getKey()).findFirst().orElse(null);
            if (p != null) {
                String qty = String.valueOf(entry.getValue());
                String name = p.getName();
                
                // Format:  [ 2 ] Nasi Goreng Spesial
                g2d.drawString("[ " + qty + " ] " + name, 10, y);
                y += 20; // Jarak agak renggang biar mudah dibaca
            }
        }
        
        g2d.drawLine(10, y, 190, y); y += 15;
        
        // Footer Kosong (Space untuk sobek kertas)
        g2d.drawString(".", 10, y); 

        return PAGE_EXISTS;
    }

    private void drawCenteredString(Graphics g, String text, int width, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        g.drawString(text, x + 10, y);
    }
}