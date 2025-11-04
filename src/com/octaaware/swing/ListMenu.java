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
        // Set a slightly darker background for better visibility
        // The menu has a gradient, but we want the list area to be slightly darker
        setOpaque(false);
        setBackground(new Color(0x1A, 0x1F, 0x2E)); // Darker blue-grey background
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
                    // Use a font that supports emojis (Segoe UI Emoji or fallback to system default)
                    Font baseFont = new Font("Segoe UI Emoji", Font.PLAIN, 13);
                    if (baseFont.getFamily().equals("Dialog")) {
                        // Fallback if Segoe UI Emoji not available
                        baseFont = new Font("Segoe UI", Font.PLAIN, 13);
                    }
                    label.setFont(baseFont);
                    
                    // Use emoji as icon fallback instead of placeholder circles
                    String emoji = getEmojiForMenu(menu.getName(), menu.getIcon());
                    String menuText = emoji != null ? emoji + "  " + menu.getName() : menu.getName();
                    label.setText(menuText);
                    
                    // Try to load icon, but if not available, use emoji in text instead
                    ImageIcon icon = loadIconSafely(menu.getIcon());
                    if (icon == null) {
                        // No icon - emoji is already in text, set icon to null
                        label.setIcon(null);
                    } else {
                        label.setIcon(icon);
                    }
                    
                    label.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 18, 10, 10));
                    // Menu text is always white for constant color
                    label.setForeground(Color.WHITE);
                    // Show a visible selected background for better contrast
                    if (isSelected) {
                        label.setOpaque(true);
                        label.setBackground(new Color(0x00, 0x32, 0x60));
                    } else {
                        label.setOpaque(false);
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

        /**
         * Returns an emoji for the menu item based on its name or icon path.
         * Returns null if no appropriate emoji is found.
         */
        private String getEmojiForMenu(String menuName, String iconPath) {
            // Try to determine emoji from icon path first
            if (iconPath != null) {
                String iconName = iconPath;
                int lastSlash = iconPath.lastIndexOf("/");
                if (lastSlash >= 0 && lastSlash < iconPath.length() - 1) {
                    iconName = iconPath.substring(lastSlash + 1);
                }
                int lastDot = iconName.lastIndexOf(".");
                if (lastDot > 0) {
                    iconName = iconName.substring(0, lastDot);
                }
                
                // Map icon names to emojis
                return switch (iconName.toLowerCase()) {
                    case "dashboard" -> "📊";
                    case "fuel" -> "⛽";
                    case "station" -> "🏪";
                    case "vehicle" -> "🚗";
                    case "compatibility" -> "✅";
                    case "settings" -> "⚙️";
                    default -> null;
                };
            }
            
            // Fallback to menu name matching
            if (menuName != null) {
                String name = menuName.toLowerCase();
                if (name.contains("dashboard")) return "📊";
                if (name.contains("fuel") && name.contains("log")) return "⛽";
                if (name.contains("station")) return "🏪";
                if (name.contains("vehicle")) return "🚗";
                if (name.contains("compatibility")) return "✅";
                if (name.contains("setting")) return "⚙️";
            }
            
            return null;
        }
        
        private ImageIcon createMenuIcon(String iconPath) {
            // This method is kept for backward compatibility but emojis are preferred
            String iconName = iconPath;
            if (iconPath != null) {
                int lastSlash = iconPath.lastIndexOf("/");
                if (lastSlash >= 0 && lastSlash < iconPath.length() - 1) {
                    iconName = iconPath.substring(lastSlash + 1);
                }
                int lastDot = iconName.lastIndexOf(".");
                if (lastDot > 0) {
                    iconName = iconName.substring(0, lastDot);
                }
            }
            if (iconName == null || iconName.isEmpty()) {
                iconName = "?";
            }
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
