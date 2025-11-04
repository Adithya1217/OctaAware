package com.octaaware.component;

import com.octaaware.event.EventMenuSelected;
import com.octaaware.model.Model_Menu;
import com.octaaware.model.Model_Menu.MenuType;
import com.octaaware.model.User;
import com.octaaware.swing.ListMenu;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BoxLayout;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;

public class Menu extends JPanel {

    private final ListMenu listMenu = new ListMenu();
    private final JLabel lbName = new JLabel("Welcome");
    private final JLabel lbVehicle = new JLabel("Vehicle not set");

    public Menu() {
        // Make menu opaque so gradient shows as a visible left panel
        setOpaque(true);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(createProfileSection());
        add(Box.createVerticalStrut(10));
        initMenuItems();
        listMenu.setSelectedIndexMenu(1);
        JScrollPane scroll = new JScrollPane(listMenu);
        scroll.setBorder(null);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        // Keep the viewport opaque with a slightly darker background for better visibility
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(new Color(0x1A, 0x1F, 0x2E)); // Darker blue-grey background
        scroll.setOpaque(false);
        add(scroll);
    }

    public void addEventMenuSelected(EventMenuSelected event) {
        listMenu.addEventMenuSelected(event);
    }

    private void initMenuItems() {
        listMenu.addItem(new Model_Menu(null, "MAIN", MenuType.TITLE));
        listMenu.addItem(new Model_Menu("icon/dashboard.png", "Dashboard", MenuType.MENU));
        listMenu.addItem(new Model_Menu("icon/fuel.png", "Add Fuel Log", MenuType.MENU));
        listMenu.addItem(new Model_Menu("icon/station.png", "Fuel Stations", MenuType.MENU));
        listMenu.addItem(new Model_Menu(null, "VEHICLE", MenuType.TITLE));
        listMenu.addItem(new Model_Menu("icon/vehicle.png", "My Vehicle", MenuType.MENU));
        listMenu.addItem(new Model_Menu("icon/compatibility.png", "Compatibility", MenuType.MENU));
        listMenu.addItem(new Model_Menu(null, "OTHER", MenuType.TITLE));
        listMenu.addItem(new Model_Menu("icon/settings.png", "Settings", MenuType.MENU));
        listMenu.addItem(new Model_Menu(null, "", MenuType.EMPTY));
    }

    private JPanel createProfileSection() {
        JPanel profilePanel = new JPanel();
        profilePanel.setOpaque(false);
        profilePanel.setLayout(new BoxLayout(profilePanel, BoxLayout.Y_AXIS));
        profilePanel.setBorder(new EmptyBorder(24, 20, 12, 20));

        JLabel avatar = new JLabel("🚗");
        avatar.setAlignmentX(CENTER_ALIGNMENT);
        avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 42));
        profilePanel.add(avatar);

        profilePanel.add(Box.createVerticalStrut(12));

        lbName.setAlignmentX(CENTER_ALIGNMENT);
        lbName.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lbName.setForeground(Color.WHITE);
        profilePanel.add(lbName);

        profilePanel.add(Box.createVerticalStrut(6));

        lbVehicle.setAlignmentX(CENTER_ALIGNMENT);
        lbVehicle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbVehicle.setForeground(new Color(255, 255, 255, 200));
        profilePanel.add(lbVehicle);

        profilePanel.add(Box.createVerticalStrut(6));
        profilePanel.add(Box.createRigidArea(new Dimension(0, 0)));

        return profilePanel;
    }

    public void showUserProfile(User user) {
        if (user == null) {
            lbName.setText("Welcome");
            lbVehicle.setText("Vehicle not set");
            return;
        }
        lbName.setText(user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : "OctaAware User");
        String make = user.getVehicleMake() != null ? user.getVehicleMake() : "";
        String model = user.getVehicleModel() != null ? user.getVehicleModel() : "";
        int year = user.getVehicleYear();
        StringBuilder vehicle = new StringBuilder();
        if (year > 0) {
            vehicle.append(year).append(' ');
        }
        vehicle.append(make);
        if (!model.isBlank()) {
            if (vehicle.length() > 0) {
                vehicle.append(' ');
            }
            vehicle.append(model);
        }
        String vehicleText = vehicle.toString().strip();
        lbVehicle.setText(vehicleText.isEmpty() ? "Vehicle not set" : vehicleText);
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gradient = new GradientPaint(0, 0, new Color(0x1C, 0xB5, 0xE0), 0, getHeight(), new Color(0x00, 0x00, 0x46));
        g2.setPaint(gradient);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paintChildren(g);
    }

    @Override
    protected void paintComponent(Graphics g) {
        // Paint the gradient background behind children (profile + menu)
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GradientPaint gradient = new GradientPaint(0, 0, new Color(0x1C, 0xB5, 0xE0), 0, getHeight(), new Color(0x00, 0x00, 0x46));
        g2.setPaint(gradient);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
