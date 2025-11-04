package com.octaaware.component;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.GroupLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;

public class Header extends JPanel {

    private JFrame parentFrame;

    public Header() {
        initComponents();
    }

    public void setParentFrame(JFrame frame) {
        this.parentFrame = frame;
    }

    private void initComponents() {
        setBackground(Color.WHITE);
        
        // Minimize button - using emoji for visibility
        JLabel minimize = new JLabel("➖");
        minimize.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        minimize.setForeground(new Color(0x66, 0x66, 0x66));
        minimize.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        minimize.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (parentFrame != null) {
                    parentFrame.setExtendedState(JFrame.ICONIFIED);
                }
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                minimize.setForeground(new Color(0x1C, 0xB5, 0xE0));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                minimize.setForeground(new Color(0x66, 0x66, 0x66));
            }
        });
        
        // Close button - using emoji for visibility
        JLabel close = new JLabel("✖");
        close.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        close.setForeground(new Color(0x66, 0x66, 0x66));
        close.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        close.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (parentFrame != null) {
                    parentFrame.dispose();
                    System.exit(0);
                }
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                close.setForeground(new Color(0xFF, 0x33, 0x33));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                close.setForeground(new Color(0x66, 0x66, 0x66));
            }
        });

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);

        layout.setHorizontalGroup(
            layout.createSequentialGroup()
                .addGap(20)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(minimize)
                .addGap(12)
                .addComponent(close)
                .addGap(20)
        );

        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.CENTER)
                .addComponent(minimize)
                .addComponent(close)
        );
    }
}
