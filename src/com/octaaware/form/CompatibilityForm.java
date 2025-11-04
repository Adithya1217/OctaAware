package com.octaaware.form;

import com.octaaware.swing.PanelBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

public class CompatibilityForm extends PanelBorder {

    private final JComboBox<String> comboYear;
    private final JLabel resultLabel;

    public CompatibilityForm() {
        setLayout(new BorderLayout());

        JPanel formPanel = new JPanel();
        formPanel.setOpaque(false);
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBorder(new EmptyBorder(20, 20, 10, 20));

        Font titleFont = new Font("Segoe UI", Font.BOLD, 20);
        Font labelFont = new Font("Segoe UI", Font.PLAIN, 14);

        JLabel titleLabel = new JLabel("Check Vehicle E20 Compatibility");
        titleLabel.setFont(titleFont);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(titleLabel);

        formPanel.add(Box.createRigidArea(new Dimension(0, 14)));

        JLabel makeLabel = new JLabel("Make");
        makeLabel.setFont(labelFont);
        makeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(makeLabel);

        JComboBox<String> comboMake = new JComboBox<>(new String[]{"Maruti Suzuki", "Honda", "Hyundai", "Tata"});
        comboMake.setFont(labelFont);
        comboMake.setAlignmentX(Component.LEFT_ALIGNMENT);
        comboMake.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        formPanel.add(comboMake);

        formPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        JLabel modelLabel = new JLabel("Model");
        modelLabel.setFont(labelFont);
        modelLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(modelLabel);

        JComboBox<String> comboModel = new JComboBox<>(new String[]{"Swift", "City", "Creta", "Nexon"});
        comboModel.setFont(labelFont);
        comboModel.setAlignmentX(Component.LEFT_ALIGNMENT);
        comboModel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        formPanel.add(comboModel);

        formPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        JLabel yearLabel = new JLabel("Year");
        yearLabel.setFont(labelFont);
        yearLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(yearLabel);

        comboYear = new JComboBox<>(new String[]{"2018", "2019", "2020", "2021", "2022", "2023", "2024", "2025"});
        comboYear.setFont(labelFont);
        comboYear.setAlignmentX(Component.LEFT_ALIGNMENT);
        comboYear.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        formPanel.add(comboYear);

        formPanel.add(Box.createRigidArea(new Dimension(0, 14)));

        JButton checkButton = new JButton("Check Compatibility");
        checkButton.setFont(labelFont.deriveFont(Font.BOLD));
        checkButton.setBackground(new Color(0x1C, 0xB5, 0xE0));
        checkButton.setForeground(Color.WHITE);
        checkButton.setFocusPainted(false);
        checkButton.setBorder(new EmptyBorder(10, 16, 10, 16));
        checkButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(checkButton);

        add(formPanel, BorderLayout.NORTH);

        resultLabel = new JLabel();
        resultLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        resultLabel.setHorizontalAlignment(SwingConstants.CENTER);
        resultLabel.setVisible(false);
        add(resultLabel, BorderLayout.CENTER);

        checkButton.addActionListener(e -> showCompatibilityResult());
    }

    private void showCompatibilityResult() {
        resultLabel.setVisible(true);
        int year = Integer.parseInt(comboYear.getSelectedItem().toString());
        if (year < 2023) {
            resultLabel.setText("Result: NOT E20 COMPATIBLE (E10 Recommended)");
            resultLabel.setForeground(Color.RED);
        } else {
            resultLabel.setText("Result: VEHICLE IS E20 COMPATIBLE");
            resultLabel.setForeground(new Color(0, 128, 0));
        }
    }
}
