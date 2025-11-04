package com.octaaware.swing;

import com.octaaware.event.EventMenuSelected;
import com.octaaware.model.Model_Menu;
import com.octaaware.model.Model_Menu.MenuType;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class ListMenu extends JList<Model_Menu> {

    private final DefaultListModel<Model_Menu> model;
    private final List<EventMenuSelected> events = new ArrayList<>();
    private int selectedIndex = -1;
    private boolean ignoreEvent;

    public ListMenu() {
        model = new DefaultListModel<>();
        setModel(model);
        setCellRenderer(new MenuItemRenderer());
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Let the parent menu paint the gradient background. Keep the list non-opaque
        // so gradient shows through but allow renderer to paint selection backgrounds.
        setOpaque(false);
        addListSelectionListener(e -> {
            if (ignoreEvent || e.getValueIsAdjusting()) {
                return;
            }
            Model_Menu menu = getSelectedValue();
            if (menu == null) {
                return;
            }
            if (menu.getType() == MenuType.MENU) {
                selectedIndex = getSelectedIndex();
                fireMenuSelected(selectedIndex);
            } else {
                revertSelection();
            }
        });
    }

    public void addItem(Model_Menu data) {
        model.addElement(data);
    }

    public void addEventMenuSelected(EventMenuSelected event) {
        events.add(event);
    }

    public void setSelectedIndexMenu(int index) {
        selectedIndex = index;
        ignoreEvent = true;
        setSelectedIndex(index);
        ignoreEvent = false;
    }

    private void fireMenuSelected(int index) {
        for (EventMenuSelected event : events) {
            event.selected(index);
        }
    }

    private void revertSelection() {
        ignoreEvent = true;
        SwingUtilities.invokeLater(() -> {
            setSelectedIndex(selectedIndex);
            ignoreEvent = false;
        });
    }

    private static class MenuItemRenderer extends DefaultListCellRenderer {

        private static final Set<String> missingIconsLogged = new HashSet<>();
        private static final Color TITLE_COLOR = new Color(0x1C, 0xB5, 0xE0);
        private static final Color ITEM_COLOR = new Color(0x35, 0x3B, 0x4A);

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Model_Menu menu) {
                if (menu.getType() == MenuType.TITLE) {
                    label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
                    label.setForeground(TITLE_COLOR);
                    label.setIcon(null);
                    label.setText(menu.getName());
                    label.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 18, 4, 10));
                    label.setOpaque(false);
                } else if (menu.getType() == MenuType.MENU) {
                    label.setFont(label.getFont().deriveFont(Font.PLAIN, 13f));
                    label.setText(menu.getName());
                    // Use icon if available, otherwise create a small placeholder icon
                    ImageIcon icon = loadIconSafely(menu.getIcon());
                    if (icon == null) {
                        icon = createPlaceholderIcon(menu.getName(), 20, ITEM_COLOR);
                    }
                    label.setIcon(icon);
                    label.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 18, 10, 10));
                    // Show a visible selected background for better contrast
                    if (isSelected) {
                        label.setOpaque(true);
                        label.setBackground(new Color(0x00, 0x32, 0x60));
                        label.setForeground(Color.WHITE);
                    } else {
                        label.setOpaque(false);
                        label.setForeground(ITEM_COLOR);
                    }
                } else {
                    label.setText(" ");
                    label.setIcon(null);
                    label.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 18, 8, 18));
                }
                label.setBackground(isSelected ? new Color(255, 255, 255, 40) : new Color(0, 0, 0, 0));
            }
            return label;
        }

        private ImageIcon loadIconSafely(String iconPath) {
            if (iconPath == null || iconPath.isEmpty()) {
                return null;
            }
            // Try multiple resource loading strategies
            java.net.URL url = null;
            
            // Try from root of classpath first
            url = getClass().getResource(iconPath);
            
            // Try relative to this class
            if (url == null) {
                url = getClass().getResource("/" + iconPath);
            }
            
            // Try without leading slash
            if (url == null && iconPath.startsWith("/")) {
                url = getClass().getResource(iconPath.substring(1));
            }
            
            if (url == null) {
                if (missingIconsLogged.add(iconPath)) {
                    System.err.println("[OctaAware] Creating placeholder for missing icon: " + iconPath);
                }
                return createMenuIcon(iconPath);
            }
            
            return new ImageIcon(url);
        }

        private ImageIcon createMenuIcon(String iconPath) {
            // Create a distinct icon based on the icon name
            String iconName = iconPath.substring(iconPath.lastIndexOf("/") + 1);
            iconName = iconName.substring(0, iconName.lastIndexOf("."));
            Color iconColor = getColorForIcon(iconName);
            return createPlaceholderIcon(iconName, 24, iconColor);
        }

        private Color getColorForIcon(String iconName) {
            // Return specific colors based on icon name for better visual distinction
            return switch (iconName.toLowerCase()) {
                case "dashboard" -> new Color(0x1CB5E0);
                case "fuel" -> new Color(0xFF6B6B);
                case "station" -> new Color(0x4ECB71);
                case "vehicle" -> new Color(0xFFA94D);
                case "compatibility" -> new Color(0x845EF7);
                case "settings" -> new Color(0x868E96);
                default -> new Color(0x1CB5E0);
            };
        }

        private ImageIcon createPlaceholderIcon(String name, int size, Color fillColor) {
            // Draw a simple colored circle with first letter of the name
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fillColor);
            g2.fillOval(0, 0, size, size);
            // Letter
            String letter = "";
            if (name != null && !name.isEmpty()) {
                letter = name.trim().substring(0, 1).toUpperCase();
            }
            g2.setFont(g2.getFont().deriveFont((float) (size * 0.55)));
            g2.setColor(Color.WHITE);
            int sw = g2.getFontMetrics().stringWidth(letter);
            int sh = g2.getFontMetrics().getAscent();
            g2.drawString(letter, (size - sw) / 2, (size + sh) / 2 - 2);
            g2.dispose();
            return new ImageIcon(img);
        }
    }
}
