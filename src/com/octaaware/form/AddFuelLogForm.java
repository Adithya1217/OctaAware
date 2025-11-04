package com.octaaware.form;

import com.octaaware.db.DatabaseService;
import com.octaaware.event.EventFormClosed;
import com.octaaware.model.FuelLog;
import com.octaaware.swing.PanelBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class AddFuelLogForm extends PanelBorder {

    private final EventFormClosed listener;
    private final JTextField txtDate = new JTextField();
    private final JTextField txtOdometer = new JTextField();
    private final JTextField txtLiters = new JTextField();
    private final JTextField txtCost = new JTextField();
    private final JTextField txtLocation = new JTextField();

    public AddFuelLogForm(EventFormClosed listener) {
        this.listener = listener;
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        JPanel formPanel = new JPanel();
        formPanel.setOpaque(false);
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        Font titleFont = new Font("Segoe UI", Font.BOLD, 20);
        Font labelFont = new Font("Segoe UI", Font.PLAIN, 14);

        JLabel titleLabel = new JLabel("Add New Fuel Log");
        titleLabel.setFont(titleFont);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(titleLabel);
        formPanel.add(Box.createRigidArea(new Dimension(0, 16)));

        addLabeledField(formPanel, "Refuel Date (YYYY-MM-DD)", txtDate, labelFont);
        txtDate.setToolTipText("Example: 2025-10-09");

        addLabeledField(formPanel, "Odometer Reading (KM)", txtOdometer, labelFont);
        addLabeledField(formPanel, "Fuel Volume (Liters)", txtLiters, labelFont);
        addLabeledField(formPanel, "Total Cost (₹)", txtCost, labelFont);
        addLabeledField(formPanel, "Location / Station", txtLocation, labelFont);

        JButton saveButton = new JButton("Save Fuel Log");
        saveButton.setFont(labelFont.deriveFont(Font.BOLD));
        saveButton.setBackground(new Color(0x1C, 0xB5, 0xE0));
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);
        saveButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveButton.setBorder(new EmptyBorder(10, 18, 10, 18));
        saveButton.addActionListener(e -> saveFuelLog());
        formPanel.add(Box.createRigidArea(new Dimension(0, 16)));
        formPanel.add(saveButton);

        add(formPanel, BorderLayout.NORTH);
    }

    private void addLabeledField(JPanel panel, String labelText, JTextField field, Font labelFont) {
        JLabel label = new JLabel(labelText);
        label.setFont(labelFont);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 6)));
        field.setFont(labelFont);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(field);
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
    }

    private void saveFuelLog() {
        try {
            LocalDate date = parseDate(txtDate.getText().trim());
            int odometer = parseInteger(txtOdometer.getText().trim(), "Odometer");
            double liters = parseDouble(txtLiters.getText().trim(), "Fuel Volume");
            double cost = parseDouble(txtCost.getText().trim(), "Total Cost");
            String location = txtLocation.getText().trim();

            if (location.isEmpty()) {
                showError("Please enter the refuel location.");
                return;
            }

            FuelLog log = new FuelLog(date, odometer, liters, cost, location);
            DatabaseService.getInstance().addFuelLog(log);

            JOptionPane.showMessageDialog(this, "Fuel log saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            if (listener != null) {
                listener.formClosed();
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to save fuel log: " + ex.getMessage());
        }
    }

    private LocalDate parseDate(String value) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Please enter a date in YYYY-MM-DD format.");
        }
        return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private int parseInteger(String value, String fieldName) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }

    private double parseDouble(String value, String fieldName) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a number.");
        }
    }

    private void clearForm() {
        txtDate.setText("");
        txtOdometer.setText("");
        txtLiters.setText("");
        txtCost.setText("");
        txtLocation.setText("");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation Error", JOptionPane.ERROR_MESSAGE);
    }
}
