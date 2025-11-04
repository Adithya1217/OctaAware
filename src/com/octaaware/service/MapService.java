package com.octaaware.service;

import com.octaaware.model.GasStation;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service class for interacting with OpenStreetMap APIs to find nearby petrol stations.
 * Uses Nominatim for geocoding and Overpass API for POI (Point of Interest) searches.
 * 
 * Rate Limiting: Nominatim requires max 1 request per second.
 */
public class MapService {

    private static final String NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org/search";
    private static final String OVERPASS_API_URL = "https://overpass-api.de/api/interpreter";
    private static final String USER_AGENT = "OctaAware/1.0";
    
    private long lastRequestTime = 0;
    private static final long MIN_REQUEST_INTERVAL_MS = 1000; // 1 second minimum

    /**
     * Geocodes a location string to latitude and longitude coordinates.
     * 
     * @param location The location string (e.g., "Bangalore, India")
     * @return An array with [latitude, longitude] or null if geocoding fails
     */
    public double[] geocodeLocation(String location) {
        if (location == null || location.trim().isEmpty()) {
            return null;
        }

        try {
            // Respect rate limiting
            enforceRateLimit();

            String encodedLocation = URLEncoder.encode(location, StandardCharsets.UTF_8);
            String urlString = NOMINATIM_BASE_URL + "?format=json&q=" + encodedLocation + "&limit=1";
            
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);

            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            String jsonResponse = response.toString();
            // Parse JSON to extract lat and lon
            // Format: [{"lat":"12.9716","lon":"77.5946",...}]
            // Use a combined pattern to ensure lat and lon are from the same object
            Pattern coordPattern = Pattern.compile("\"lat\":\"([-\\d.]+)\".*?\"lon\":\"([-\\d.]+)\"");
            Matcher matcher = coordPattern.matcher(jsonResponse);
            
            if (matcher.find()) {
                double lat = Double.parseDouble(matcher.group(1));
                double lon = Double.parseDouble(matcher.group(2));
                return new double[]{lat, lon};
            }

        } catch (Exception e) {
            System.err.println("[MapService] Geocoding error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Searches for nearby petrol stations using Overpass API.
     * 
     * @param lat Latitude of the center point
     * @param lon Longitude of the center point
     * @param radiusKm Search radius in kilometers
     * @return List of GasStation objects found within the radius
     */
    public List<GasStation> searchNearbyPetrolStations(double lat, double lon, double radiusKm) {
        List<GasStation> stations = new ArrayList<>();
        
        try {
            // Overpass API query to find fuel stations within radius
            // Uses Overpass QL to search for amenity=fuel or shop=fuel
            String query = "[out:json][timeout:25];"
                    + "(node[\"amenity\"=\"fuel\"](around:" + (radiusKm * 1000) + "," + lat + "," + lon + ");"
                    + "node[\"shop\"=\"fuel\"](around:" + (radiusKm * 1000) + "," + lat + "," + lon + ");"
                    + "way[\"amenity\"=\"fuel\"](around:" + (radiusKm * 1000) + "," + lat + "," + lon + ");"
                    + "way[\"shop\"=\"fuel\"](around:" + (radiusKm * 1000) + "," + lat + "," + lon + ");"
                    + ");"
                    + "out center meta;";

            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String urlString = OVERPASS_API_URL + "?data=" + encodedQuery;

            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);

            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                System.err.println("[MapService] Overpass API error: " + responseCode);
                return stations;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            String jsonResponse = response.toString();
            stations = parseOverpassResponse(jsonResponse, lat, lon);

        } catch (Exception e) {
            System.err.println("[MapService] Station search error: " + e.getMessage());
        }
        
        return stations;
    }

    /**
     * Parses Overpass API JSON response and creates GasStation objects.
     * Uses regex-based parsing since we're using pure Java without JSON libraries.
     */
    private List<GasStation> parseOverpassResponse(String json, double centerLat, double centerLon) {
        List<GasStation> stations = new ArrayList<>();
        
        // Overpass returns: {"elements": [{"type":"node","lat":...,"lon":...,"tags":{"name":"..."}}]}
        // Parse elements array - look for nodes with lat/lon
        // Pattern to match: "type":"node" ... "lat":number ... "lon":number ... "tags":{...}
        Pattern nodePattern = Pattern.compile(
            "\"type\":\"node\"[^}]*?\"lat\":([-\\d.]+)[^}]*?\"lon\":([-\\d.]+)[^}]*?\"tags\":\\{([^}]*?)\\}");
        
        Pattern namePattern = Pattern.compile("\"name\":\"([^\"]+)\"");
        Pattern addrPattern = Pattern.compile("\"addr:full\":\"([^\"]+)\"|\"addr:street\":\"([^\"]+)\"|\"addr\":\"([^\"]+)\"");
        
        Matcher nodeMatcher = nodePattern.matcher(json);
        
        while (nodeMatcher.find()) {
            try {
                double stationLat = Double.parseDouble(nodeMatcher.group(1));
                double stationLon = Double.parseDouble(nodeMatcher.group(2));
                String tags = nodeMatcher.group(3);
                
                String name = "Petrol Station";
                Matcher nameMatcher = namePattern.matcher(tags);
                if (nameMatcher.find()) {
                    name = nameMatcher.group(1);
                }
                
                String address = "";
                Matcher addrMatcher = addrPattern.matcher(tags);
                if (addrMatcher.find()) {
                    // Try addr:full first, then addr:street, then addr
                    address = addrMatcher.group(1);
                    if (address == null || address.isEmpty()) {
                        address = addrMatcher.group(2);
                    }
                    if (address == null || address.isEmpty()) {
                        address = addrMatcher.group(3);
                    }
                }
                
                GasStation station = new GasStation(name, address, stationLat, stationLon);
                station.calculateDistance(centerLat, centerLon);
                stations.add(station);
                
            } catch (Exception e) {
                // Skip malformed entries - continue to next match
                continue;
            }
        }
        
        // If no nodes found, try alternative pattern for ways (which have center coordinates)
        if (stations.isEmpty()) {
            Pattern wayPattern = Pattern.compile(
                "\"type\":\"way\"[^}]*?\"center\":\\{\"lat\":([-\\d.]+),\"lon\":([-\\d.]+)\\}[^}]*?\"tags\":\\{([^}]*?)\\}");
            Matcher wayMatcher = wayPattern.matcher(json);
            
            while (wayMatcher.find()) {
                try {
                    double stationLat = Double.parseDouble(wayMatcher.group(1));
                    double stationLon = Double.parseDouble(wayMatcher.group(2));
                    String tags = wayMatcher.group(3);
                    
                    String name = "Petrol Station";
                    Matcher nameMatcher = namePattern.matcher(tags);
                    if (nameMatcher.find()) {
                        name = nameMatcher.group(1);
                    }
                    
                    String address = "";
                    Matcher addrMatcher = addrPattern.matcher(tags);
                    if (addrMatcher.find()) {
                        address = addrMatcher.group(1);
                        if (address == null || address.isEmpty()) {
                            address = addrMatcher.group(2);
                        }
                        if (address == null || address.isEmpty()) {
                            address = addrMatcher.group(3);
                        }
                    }
                    
                    GasStation station = new GasStation(name, address, stationLat, stationLon);
                    station.calculateDistance(centerLat, centerLon);
                    stations.add(station);
                    
                } catch (Exception e) {
                    continue;
                }
            }
        }
        
        // Sort by distance
        stations.sort((a, b) -> Double.compare(a.getDistance(), b.getDistance()));
        
        return stations;
    }

    /**
     * Generates a static map image URL showing the location and stations.
     * Uses OpenStreetMap tile server approach or returns a simple map preview URL.
     * 
     * @param lat Center latitude
     * @param lon Center longitude
     * @param stations List of stations to mark on map
     * @return URL string for the map image
     */
    public String getStaticMapImageUrl(double lat, double lon, List<GasStation> stations) {
        // For simplicity, use OpenStreetMap static map tile server
        // Alternative: Use a service like staticmapmaker.com or generate via Nominatim preview
        
        // Using OpenStreetMap tile server (requires zoom level and tile coordinates)
        // For a simpler approach, we'll construct a URL that can be used with JLabel and ImageIcon
        // This is a basic implementation - in production, you might use a proper static map service
        
        // Using a simple tile-based approach
        int zoom = 14;
        if (stations.size() > 10) {
            zoom = 13; // Zoom out if many stations
        }
        
        // Calculate approximate tile coordinates (simplified)
        double n = Math.pow(2, zoom);
        int xtile = (int) ((lon + 180) / 360 * n);
        int ytile = (int) ((1 - Math.log(Math.tan(Math.toRadians(lat)) + 
                1 / Math.cos(Math.toRadians(lat))) / Math.PI) / 2 * n);
        
        // Use OpenStreetMap tile server (requires proper attribution)
        // Note: This is a basic implementation. For production, consider using a proper static map API
        String baseUrl = "https://tile.openstreetmap.org/" + zoom + "/" + xtile + "/" + ytile + ".png";
        
        return baseUrl;
    }

    /**
     * Enforces rate limiting to respect Nominatim's 1 request per second policy.
     */
    private void enforceRateLimit() {
        long currentTime = System.currentTimeMillis();
        long timeSinceLastRequest = currentTime - lastRequestTime;
        
        if (timeSinceLastRequest < MIN_REQUEST_INTERVAL_MS) {
            try {
                Thread.sleep(MIN_REQUEST_INTERVAL_MS - timeSinceLastRequest);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        lastRequestTime = System.currentTimeMillis();
    }

    /**
     * Gets a simpler map preview URL using Nominatim's map preview feature.
     * This is a fallback method that provides a basic map view.
     */
    public String getSimpleMapUrl(double lat, double lon) {
        // Use Nominatim's map preview (requires proper formatting)
        return String.format("https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f&zoom=14", lat, lon);
    }
}

