package com.octaaware.form;

import com.octaaware.model.GasStation;
import com.octaaware.service.MapService;
import com.octaaware.swing.PanelBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.text.DecimalFormat;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Form for displaying nearby petrol stations with map view and station list.
 * Integrates with OpenStreetMap APIs to find and display stations.
 */
public class FuelStationsForm extends PanelBorder {

    private final MapService mapService = new MapService();
    private final JTextField locationField = new JTextField();
    private final JButton searchButton = new JButton("Search");
    private final JButton refreshButton = new JButton("Refresh");
    private final JLabel mapLabel = new JLabel("Map will appear here");
    private final JLabel statusLabel = new JLabel("Enter a location and click Search");
    private final DefaultTableModel stationTableModel = new DefaultTableModel(
            new Object[]{"Name", "Address", "Distance (km)"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    
    private double currentLat = 12.9716; // Default: Bangalore
    private double currentLon = 77.5946;
    private List<GasStation> currentStations = null;

    public FuelStationsForm() {
        initComponents();
        // Set default location
        locationField.setText("Bangalore, India");
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        
        // Top panel: Location input and buttons
        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);
        
        // Center panel: Map display
        JPanel mapPanel = createMapPanel();
        add(mapPanel, BorderLayout.CENTER);
        
        // Bottom panel: Station list
        JPanel listPanel = createListPanel();
        add(listPanel, BorderLayout.SOUTH);
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(20, 20, 10, 20));

        Font titleFont = new Font("Segoe UI", Font.BOLD, 20);
        Font labelFont = new Font("Segoe UI", Font.PLAIN, 14);

        JLabel titleLabel = new JLabel("Nearby Petrol Stations");
        titleLabel.setFont(titleFont);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        // Location input row
        JPanel inputRow = new JPanel();
        inputRow.setOpaque(false);
        inputRow.setLayout(new BoxLayout(inputRow, BoxLayout.X_AXIS));
        inputRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel locationLabel = new JLabel("Location:");
        locationLabel.setFont(labelFont);
        inputRow.add(locationLabel);
        inputRow.add(Box.createRigidArea(new Dimension(10, 0)));

        locationField.setFont(labelFont);
        locationField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        locationField.setPreferredSize(new Dimension(300, 36));
        inputRow.add(locationField);
        inputRow.add(Box.createRigidArea(new Dimension(10, 0)));

        searchButton.setFont(labelFont.deriveFont(Font.BOLD));
        searchButton.setBackground(new Color(0x1C, 0xB5, 0xE0));
        searchButton.setForeground(Color.WHITE);
        searchButton.setFocusPainted(false);
        searchButton.setBorder(new EmptyBorder(8, 16, 8, 16));
        searchButton.addActionListener(e -> performSearch());
        inputRow.add(searchButton);
        inputRow.add(Box.createRigidArea(new Dimension(10, 0)));

        refreshButton.setFont(labelFont);
        refreshButton.setBackground(new Color(0x95, 0x95, 0x95));
        refreshButton.setForeground(Color.WHITE);
        refreshButton.setFocusPainted(false);
        refreshButton.setBorder(new EmptyBorder(8, 16, 8, 16));
        refreshButton.addActionListener(e -> refreshStations());
        refreshButton.setEnabled(false);
        inputRow.add(refreshButton);

        panel.add(inputRow);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(0x66, 0x66, 0x66));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(statusLabel);

        return panel;
    }

    private JPanel createMapPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        mapLabel.setHorizontalAlignment(JLabel.CENTER);
        mapLabel.setVerticalAlignment(JLabel.CENTER);
        mapLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        mapLabel.setForeground(new Color(0x99, 0x99, 0x99));
        mapLabel.setPreferredSize(new Dimension(0, 300));
        mapLabel.setMinimumSize(new Dimension(400, 300));
        mapLabel.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(0xDD, 0xDD, 0xDD), 1));

        JScrollPane scrollPane = new JScrollPane(mapLabel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createListPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(10, 20, 20, 20));

        JLabel listTitle = new JLabel("Found Stations:");
        listTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        panel.add(listTitle, BorderLayout.NORTH);

        JTable stationTable = new JTable(stationTableModel);
        stationTable.setRowHeight(28);
        stationTable.getTableHeader().setReorderingAllowed(false);
        stationTable.setFillsViewportHeight(true);
        stationTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JScrollPane scrollPane = new JScrollPane(stationTable);
        scrollPane.setPreferredSize(new Dimension(0, 200));
        scrollPane.setBorder(null);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void performSearch() {
        String location = locationField.getText().trim();
        if (location.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a location.", "Input Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        statusLabel.setText("Searching for location...");
        searchButton.setEnabled(false);
        refreshButton.setEnabled(false);

        // Perform search in background thread to avoid blocking UI
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                try {
                    // Geocode location
                    double[] coords = mapService.geocodeLocation(location);
                    if (coords == null || coords.length != 2) {
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("Location not found. Please try a different location.");
                            searchButton.setEnabled(true);
                            JOptionPane.showMessageDialog(FuelStationsForm.this,
                                    "Could not find the specified location. Please try a more specific location.",
                                    "Location Not Found", JOptionPane.ERROR_MESSAGE);
                        });
                        return null;
                    }

                    currentLat = coords[0];
                    currentLon = coords[1];

                    SwingUtilities.invokeLater(() -> statusLabel.setText("Finding nearby stations..."));

                    // Search for nearby stations
                    List<GasStation> stations = mapService.searchNearbyPetrolStations(
                            currentLat, currentLon, 5.0); // 5km radius

                    SwingUtilities.invokeLater(() -> {
                        currentStations = stations;
                        updateStationList(stations);
                        updateMapDisplay();
                        statusLabel.setText("Found " + stations.size() + " station(s) within 5km");
                        searchButton.setEnabled(true);
                        refreshButton.setEnabled(true);
                    });

                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Error: " + e.getMessage());
                        searchButton.setEnabled(true);
                        JOptionPane.showMessageDialog(FuelStationsForm.this,
                                "Error searching for stations: " + e.getMessage(),
                                "Search Error", JOptionPane.ERROR_MESSAGE);
                    });
                }
                return null;
            }
        };
        worker.execute();
    }

    private void refreshStations() {
        if (currentStations != null && !currentStations.isEmpty()) {
            performSearch(); // Re-run search with current location
        }
    }

    private void updateStationList(List<GasStation> stations) {
        stationTableModel.setRowCount(0);
        DecimalFormat df = new DecimalFormat("0.00");

        for (GasStation station : stations) {
            String name = station.getName() != null ? station.getName() : "Unknown";
            String address = station.getAddress() != null && !station.getAddress().isEmpty()
                    ? station.getAddress() : "Address not available";
            String distance = df.format(station.getDistance());

            stationTableModel.addRow(new Object[]{name, address, distance});
        }
    }

    private void updateMapDisplay() {
        try {
            // For a simple implementation, we'll show a message with coordinates
            // In a production app, you might load an actual map image
            String mapText = String.format("Location: %.4f, %.4f\n%d station(s) found",
                    currentLat, currentLon,
                    currentStations != null ? currentStations.size() : 0);
            
            mapLabel.setText("<html><div style='text-align:center; padding:20px;'>" +
                    "<h3>Map View</h3>" +
                    "<p>Coordinates: " + String.format("%.4f, %.4f", currentLat, currentLon) + "</p>" +
                    "<p>Stations found: " + (currentStations != null ? currentStations.size() : 0) + "</p>" +
                    "<p style='color:#666; font-size:11px;'>Map visualization would appear here.<br>" +
                    "OpenStreetMap integration available via API.</p>" +
                    "</div></html>");
            mapLabel.setHorizontalAlignment(JLabel.CENTER);
            
            // Attempt to load a simple map preview (optional)
            // This could be enhanced to actually load map tiles or use a web view
            try {
                String mapUrl = mapService.getSimpleMapUrl(currentLat, currentLon);
                // For now, we'll just display the URL info
                // In a full implementation, you could use JEditorPane with HTML
                // or integrate a proper map component
            } catch (Exception e) {
                // Ignore map loading errors
            }

        } catch (Exception e) {
            mapLabel.setText("Error displaying map");
        }
    }
}
