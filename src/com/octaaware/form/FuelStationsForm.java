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
import javax.swing.JEditorPane;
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
    private final JEditorPane mapEditorPane = new JEditorPane();
    private final JButton openMapButton = new JButton("Open Interactive Map");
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
    private String currentMapUrl = null;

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

        // Configure JEditorPane for HTML content
        mapEditorPane.setContentType("text/html");
        mapEditorPane.setEditable(false);
        mapEditorPane.setBackground(Color.WHITE);
        mapEditorPane.setPreferredSize(new Dimension(0, 280));
        mapEditorPane.setMinimumSize(new Dimension(400, 280));
        mapEditorPane.setBorder(javax.swing.BorderFactory.createLineBorder(new Color(0xDD, 0xDD, 0xDD), 1));
        
        // Add hyperlink listener to handle link clicks
        mapEditorPane.addHyperlinkListener(e -> {
            if (e.getEventType() == javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                try {
                    java.awt.Desktop.getDesktop().browse(e.getURL().toURI());
                } catch (Exception ex) {
                    System.err.println("Error opening URL: " + ex.getMessage());
                }
            }
        });
        
        // Set initial "coming soon" message
        String initialHtml = "<html><head><style>body { font-family: 'Segoe UI', sans-serif; text-align: center; color: #999999; padding: 50px; }</style></head><body><h3>Map View</h3><p>Enter a location and click Search to view nearby petrol stations.</p></body></html>";
        mapEditorPane.setText(initialHtml);

        JScrollPane scrollPane = new JScrollPane(mapEditorPane);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Add button panel below the map
        JPanel buttonPanel = new JPanel();
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
        openMapButton.setBackground(new Color(0x1C, 0xB5, 0xE0));
        openMapButton.setForeground(Color.WHITE);
        openMapButton.setFocusPainted(false);
        openMapButton.setBorder(new EmptyBorder(8, 16, 8, 16));
        openMapButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        openMapButton.setEnabled(false);
        openMapButton.addActionListener(e -> {
            if (currentMapUrl != null) {
                try {
                    java.awt.Desktop.getDesktop().browse(new java.net.URI(currentMapUrl));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, 
                        "Unable to open map. URL: " + currentMapUrl,
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        buttonPanel.add(openMapButton);
        panel.add(buttonPanel, BorderLayout.SOUTH);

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
                            showErrorMap("Location not found. Please try a more specific location.");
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
                        if (stations.isEmpty()) {
                            statusLabel.setText("No stations found within 5km");
                        } else {
                            statusLabel.setText("Found " + stations.size() + " station(s) within 5km");
                        }
                        searchButton.setEnabled(true);
                        refreshButton.setEnabled(true);
                    });

                } catch (Exception e) {
                    // Handle all exceptions (network errors, API failures, etc.)
                    String errorMessage = "Unable to fetch data";
                    String detailMessage = "Unable to fetch data. Please try again later.";
                    
                    // Check if it's a network-related error
                    Throwable cause = e.getCause();
                    if (e instanceof java.net.UnknownHostException || 
                        (cause != null && cause instanceof java.net.UnknownHostException)) {
                        errorMessage = "Unable to fetch data. Please check your internet connection.";
                        detailMessage = "Unable to fetch data. Please check your internet connection.";
                    }
                    
                    final String finalErrorMessage = errorMessage;
                    final String finalDetailMessage = detailMessage;
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Unable to fetch data");
                        searchButton.setEnabled(true);
                        showErrorMap(finalErrorMessage);
                        JOptionPane.showMessageDialog(FuelStationsForm.this,
                                finalDetailMessage,
                                "Connection Error", JOptionPane.ERROR_MESSAGE);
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

    /**
     * Updates the map display with HTML content showing the location and stations.
     * Modular method that separates map rendering logic.
     */
    private void updateMapDisplay() {
        try {
            // Get map panel dimensions
            int mapWidth = mapEditorPane.getWidth() > 0 ? mapEditorPane.getWidth() : 600;
            int mapHeight = mapEditorPane.getHeight() > 0 ? mapEditorPane.getHeight() : 280;
            
            // Generate map URL for the button
            int zoom = 14;
            if (currentStations != null && currentStations.size() > 10) {
                zoom = 13;
            } else if (currentStations != null && currentStations.size() > 5) {
                zoom = 14;
            } else {
                zoom = 15;
            }
            currentMapUrl = String.format("https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f&zoom=%d",
                currentLat, currentLon, zoom);
            
            // Generate HTML map content using MapService
            String htmlContent = generateMapHtmlContent(currentLat, currentLon, currentStations, mapWidth, mapHeight);
            mapEditorPane.setText(htmlContent);
            
            // Enable the button
            openMapButton.setEnabled(true);
            
        } catch (Exception e) {
            // Show error map if rendering fails
            showErrorMap("Error displaying map");
            openMapButton.setEnabled(false);
        }
    }

    /**
     * Generates HTML content for the map display.
     * Modular method that separates HTML generation logic.
     * 
     * @param lat Latitude
     * @param lon Longitude
     * @param stations List of stations
     * @param width Map width
     * @param height Map height
     * @return HTML string
     */
    private String generateMapHtmlContent(double lat, double lon, List<GasStation> stations, int width, int height) {
        if (stations == null || stations.isEmpty()) {
            // Show map with no stations message
            return mapService.generateErrorMapHtml("No stations found in this area", width, height);
        }
        
        // Generate map HTML with stations
        return mapService.generateMapHtml(lat, lon, stations, width, height);
    }

    /**
     * Shows an error message in the map display area.
     * 
     * @param errorMessage Error message to display
     */
    private void showErrorMap(String errorMessage) {
        try {
            int mapWidth = mapEditorPane.getWidth() > 0 ? mapEditorPane.getWidth() : 600;
            int mapHeight = mapEditorPane.getHeight() > 0 ? mapEditorPane.getHeight() : 300;
            String errorHtml = mapService.generateErrorMapHtml(errorMessage, mapWidth, mapHeight);
            mapEditorPane.setText(errorHtml);
        } catch (Exception e) {
            // Fallback to simple text if HTML generation fails
            mapEditorPane.setText("<html><body style='text-align:center; padding:50px; color:#999999;'>" + 
                    errorMessage + "</body></html>");
        }
    }
}
