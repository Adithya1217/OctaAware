package com.octaaware.form;

import com.octaaware.swing.PanelBorder;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JLabel;

public class SettingsForm extends PanelBorder {

    public SettingsForm() {
        setLayout(new GridBagLayout());
        JLabel label = new JLabel("Settings - Coming Soon");
        label.setFont(new Font("Segoe UI", Font.BOLD, 20));
        add(label, new GridBagConstraints());
    }
}
