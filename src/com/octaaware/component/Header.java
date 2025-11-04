package com.octaaware.component;

import java.awt.Color;
import java.awt.Font;
import javax.swing.GroupLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;

public class Header extends JPanel {

    public Header() {
        initComponents();
    }

    private void initComponents() {
        setBackground(Color.WHITE);
        JLabel notifications = new JLabel("🔔");
        notifications.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        notifications.setForeground(new Color(0x1C, 0xB5, 0xE0));
        JLabel profile = new JLabel("👤");
        profile.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        profile.setForeground(new Color(0x1C, 0xB5, 0xE0));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);

        layout.setHorizontalGroup(
            layout.createSequentialGroup()
                .addGap(20)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(notifications)
                .addGap(18)
                .addComponent(profile)
                .addGap(20)
        );

        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.CENTER)
                .addComponent(notifications)
                .addComponent(profile)
        );
    }
}
