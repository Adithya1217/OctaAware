package com.octaaware.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class Card extends JPanel {

    private final JLabel lbTitle = new JLabel();
    private final JLabel lbValue = new JLabel();
    private final JLabel lbIcon = new JLabel();

    private static final Set<String> missingIconLogged = new HashSet<>();

    private Color color1 = new Color(0x74, 0x1B, 0xC8);
    private Color color2 = new Color(0xC4, 0x5B, 0xE5);

    public Card() {
        setOpaque(false);
        lbTitle.setForeground(Color.WHITE);
        lbValue.setForeground(Color.WHITE);
        lbTitle.setFont(lbTitle.getFont().deriveFont(14f));
        lbValue.setFont(lbValue.getFont().deriveFont(24f));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);

        layout.setHorizontalGroup(
            layout.createSequentialGroup()
                .addGap(20)
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(lbTitle)
                    .addComponent(lbValue))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lbIcon)
                .addGap(20)
        );

        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.CENTER)
                .addGroup(layout.createSequentialGroup()
                    .addGap(20)
                    .addComponent(lbTitle)
                    .addGap(4)
                    .addComponent(lbValue)
                    .addGap(20))
                .addComponent(lbIcon)
        );
    }

    public void setData(String title, String value, String iconPath) {
        lbTitle.setText(title);
        lbValue.setText(value);
        lbIcon.setIcon(loadIcon(iconPath));
    }

    private ImageIcon loadIcon(String iconPath) {
        if (iconPath == null || iconPath.isEmpty()) {
            return null;
        }
        // Try multiple resource loading strategies for compatibility
        java.net.URL url = getClass().getResource(iconPath);
        
        // Try with leading slash if not present
        if (url == null && !iconPath.startsWith("/")) {
            url = getClass().getResource("/" + iconPath);
        }
        
        // Try without leading slash if present
        if (url == null && iconPath.startsWith("/")) {
            url = getClass().getResource(iconPath.substring(1));
        }
        
        if (url == null) {
            if (missingIconLogged.add(iconPath)) {
                System.err.println("[OctaAware] Missing card icon resource: " + iconPath);
            }
            // Return a small generated placeholder icon so the card layout remains consistent
            return createPlaceholderIcon(getNameInitials(lbTitle.getText()), 36, new Color(255, 255, 255, 120));
        }
        return new ImageIcon(url);
    }

    private String getNameInitials(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String[] parts = text.trim().split("\\s+");
        String initials = "";
        for (String p : parts) {
            if (!p.isEmpty()) {
                initials += p.substring(0, 1).toUpperCase();
            }
            if (initials.length() >= 2) break;
        }
        return initials;
    }

    private ImageIcon createPlaceholderIcon(String label, int size, Color fill) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillOval(0, 0, size, size);
        g2.setColor(Color.WHITE);
        g2.setFont(g2.getFont().deriveFont((float) (size * 0.45)));
        String text = label != null ? label : "";
        int sw = g2.getFontMetrics().stringWidth(text);
        int sh = g2.getFontMetrics().getAscent();
        g2.drawString(text, (size - sw) / 2, (size + sh) / 2 - 2);
        g2.dispose();
        return new ImageIcon(img);
    }

    public void setGradient(Color color1, Color color2) {
        this.color1 = color1;
        this.color2 = color2;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gradient = new GradientPaint(0, 0, color1, getWidth(), getHeight(), color2);
        g2.setPaint(gradient);
        RoundRectangle2D.Float round = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20);
        g2.fill(round);
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(new Color(255, 255, 255, 60));
        g2.draw(round);
        g2.dispose();
        super.paintComponent(g);
    }
}
