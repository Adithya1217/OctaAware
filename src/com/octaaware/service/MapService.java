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
    
    // Store coordinates for alternative URL method
    private double lat = 0;
    private double lon = 0;
    private int zoom = 14;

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
            
            // Debug: Log response length and structure
            System.out.println("[MapService] Overpass API response length: " + jsonResponse.length());
            System.out.println("[MapService] Response contains 'elements': " + jsonResponse.contains("\"elements\""));
            System.out.println("[MapService] Response contains 'error': " + jsonResponse.contains("\"error\""));
            
            if (jsonResponse.length() < 1000) {
                System.out.println("[MapService] Full response: " + jsonResponse);
            } else {
                System.out.println("[MapService] Response preview (first 1000 chars): " + jsonResponse.substring(0, 1000));
                // Also show last 500 chars to see structure
                System.out.println("[MapService] Response preview (last 500 chars): " + jsonResponse.substring(jsonResponse.length() - 500));
            }
            
            stations = parseOverpassResponse(jsonResponse, lat, lon);
            System.out.println("[MapService] Final result: Parsed " + stations.size() + " stations");
            
            if (stations.isEmpty() && jsonResponse.contains("\"elements\"")) {
                System.out.println("[MapService] WARNING: Response has elements but parsing returned 0 stations!");
            }

        } catch (Exception e) {
            System.err.println("[MapService] Station search error: " + e.getMessage());
            e.printStackTrace();
        }
        
        return stations;
    }

    /**
     * Parses Overpass API JSON response and creates GasStation objects.
     * Uses regex-based parsing since we're using pure Java without JSON libraries.
     * Improved parsing to handle nested JSON structures better.
     */
    private List<GasStation> parseOverpassResponse(String json, double centerLat, double centerLon) {
        List<GasStation> stations = new ArrayList<>();
        
        if (json == null || json.trim().isEmpty()) {
            System.err.println("[MapService] Empty JSON response");
            return stations;
        }
        
        // Check if response contains error
        if (json.contains("\"error\"")) {
            System.err.println("[MapService] Overpass API returned error: " + json);
            return stations;
        }
        
        // Improved parsing: Look for elements array and parse each element
        // Overpass JSON format: {"elements": [{"type":"node","lat":12.9716,"lon":77.5946,"tags":{"amenity":"fuel","name":"..."}}]}
        
        // First, try to find elements array
        int elementsStart = json.indexOf("\"elements\":");
        if (elementsStart == -1) {
            System.err.println("[MapService] No 'elements' array found in response");
            // Try alternative format
            if (json.contains("\"type\":\"node\"")) {
                System.out.println("[MapService] Found node elements but no 'elements' key - trying alternative parsing");
                // Response might be directly an array
                return parseDirectElements(json, centerLat, centerLon);
            }
            return stations;
        }
        
        // Extract elements array content
        int arrayStart = json.indexOf("[", elementsStart);
        if (arrayStart == -1) {
            System.err.println("[MapService] No array start found");
            return stations;
        }
        
        // Find matching closing bracket (simplified - count braces)
        int arrayDepth = 0;
        int arrayEnd = arrayStart + 1;
        for (int i = arrayStart; i < json.length(); i++) {
            if (json.charAt(i) == '[') arrayDepth++;
            if (json.charAt(i) == ']') {
                arrayDepth--;
                if (arrayDepth == 0) {
                    arrayEnd = i;
                    break;
                }
            }
        }
        
        String elementsJson = json.substring(arrayStart, arrayEnd + 1);
        System.out.println("[MapService] Elements JSON length: " + elementsJson.length());
        System.out.println("[MapService] Elements JSON preview: " + elementsJson.substring(0, Math.min(300, elementsJson.length())));
        
        // Simplified parsing: Split elements by finding each element object
        // Pattern to match complete element objects: {"type":"node",...}
        // We'll parse each element individually by finding object boundaries
        
        int elementCount = 0;
        int nodeCount = 0;
        int wayCount = 0;
        
        // Find each element object by looking for opening braces
        int pos = 0;
        while (pos < elementsJson.length()) {
            int objStart = elementsJson.indexOf("{", pos);
            if (objStart == -1) break;
            
            // Find matching closing brace
            int depth = 0;
            int objEnd = objStart;
            for (int i = objStart; i < elementsJson.length(); i++) {
                char c = elementsJson.charAt(i);
                if (c == '{') depth++;
                if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        objEnd = i;
                        break;
                    }
                }
            }
            
            if (objEnd <= objStart) {
                pos = objStart + 1;
                continue;
            }
            
            String elementJson = elementsJson.substring(objStart, objEnd + 1);
            elementCount++;
            
            try {
                // Extract lat/lon for nodes
                double stationLat = 0;
                double stationLon = 0;
                boolean hasCoordinates = false;
                
                // Try to find lat/lon for nodes - use more flexible patterns
                Pattern latPattern = Pattern.compile("\"lat\"\\s*:\\s*([-\\d.]+)");
                Pattern lonPattern = Pattern.compile("\"lon\"\\s*:\\s*([-\\d.]+)");
                Matcher latMatcher = latPattern.matcher(elementJson);
                Matcher lonMatcher = lonPattern.matcher(elementJson);
                
                if (latMatcher.find() && lonMatcher.find()) {
                    stationLat = Double.parseDouble(latMatcher.group(1));
                    stationLon = Double.parseDouble(lonMatcher.group(1));
                    hasCoordinates = true;
                    System.out.println("[MapService] Found node coordinates: " + stationLat + ", " + stationLon);
                } else {
                    // Try center for ways - multiple patterns
                    Pattern centerPattern1 = Pattern.compile("\"center\"\\s*:\\s*\\{\"lat\"\\s*:\\s*([-\\d.]+)\\s*,\\s*\"lon\"\\s*:\\s*([-\\d.]+)\\}");
                    Pattern centerPattern2 = Pattern.compile("\"center\"\\s*:\\s*\\{\"lon\"\\s*:\\s*([-\\d.]+)\\s*,\\s*\"lat\"\\s*:\\s*([-\\d.]+)\\}");
                    
                    Matcher centerMatcher1 = centerPattern1.matcher(elementJson);
                    Matcher centerMatcher2 = centerPattern2.matcher(elementJson);
                    
                    if (centerMatcher1.find()) {
                        stationLat = Double.parseDouble(centerMatcher1.group(1));
                        stationLon = Double.parseDouble(centerMatcher1.group(2));
                        hasCoordinates = true;
                        System.out.println("[MapService] Found way center coordinates: " + stationLat + ", " + stationLon);
                    } else if (centerMatcher2.find()) {
                        stationLon = Double.parseDouble(centerMatcher2.group(1));
                        stationLat = Double.parseDouble(centerMatcher2.group(2));
                        hasCoordinates = true;
                        System.out.println("[MapService] Found way center coordinates (reversed): " + stationLat + ", " + stationLon);
                    }
                }
                
                if (!hasCoordinates) {
                    System.out.println("[MapService] Element " + elementCount + " has no coordinates, skipping");
                    pos = objEnd + 1;
                    continue;
                }
                
                // Extract tags
                String name = "Petrol Station";
                String address = "";
                
                int tagsStart = elementJson.indexOf("\"tags\":");
                if (tagsStart != -1) {
                    int tagsObjStart = elementJson.indexOf("{", tagsStart);
                    if (tagsObjStart != -1) {
                        int tagsDepth = 0;
                        int tagsObjEnd = tagsObjStart;
                        for (int i = tagsObjStart; i < elementJson.length(); i++) {
                            char c = elementJson.charAt(i);
                            if (c == '{') tagsDepth++;
                            if (c == '}') {
                                tagsDepth--;
                                if (tagsDepth == 0) {
                                    tagsObjEnd = i;
                                    break;
                                }
                            }
                        }
                        String tagsJson = elementJson.substring(tagsObjStart, tagsObjEnd + 1);
                        
                        // Extract name
                        Pattern namePattern = Pattern.compile("\"name\":\\s*\"([^\"]+)\"");
                        Matcher nameMatcher = namePattern.matcher(tagsJson);
                        if (nameMatcher.find()) {
                            name = nameMatcher.group(1);
                        }
                        
                        // Extract address - try multiple formats
                        Pattern addrPattern = Pattern.compile("\"addr:full\":\\s*\"([^\"]+)\"|\"addr:street\":\\s*\"([^\"]+)\"|\"addr\":\\s*\"([^\"]+)\"");
                        Matcher addrMatcher = addrPattern.matcher(tagsJson);
                        if (addrMatcher.find()) {
                            if (addrMatcher.group(1) != null && !addrMatcher.group(1).isEmpty()) {
                                address = addrMatcher.group(1);
                            } else if (addrMatcher.group(2) != null && !addrMatcher.group(2).isEmpty()) {
                                address = addrMatcher.group(2);
                            } else if (addrMatcher.group(3) != null && !addrMatcher.group(3).isEmpty()) {
                                address = addrMatcher.group(3);
                            }
                        }
                    }
                }
                
                GasStation station = new GasStation(name, address, stationLat, stationLon);
                station.calculateDistance(centerLat, centerLon);
                stations.add(station);
                
                if (elementJson.contains("\"type\":\"node\"")) {
                    nodeCount++;
                } else if (elementJson.contains("\"type\":\"way\"")) {
                    wayCount++;
                }
                
            } catch (Exception e) {
                System.err.println("[MapService] Error parsing element " + elementCount + ": " + e.getMessage());
                // Continue to next element
            }
            
            pos = objEnd + 1;
        }
        
        System.out.println("[MapService] Processed " + elementCount + " elements, found " + nodeCount + " nodes and " + wayCount + " ways");
        
        // If we found elements but no stations, try a simpler fallback approach
        if (stations.isEmpty() && elementCount > 0) {
            System.out.println("[MapService] Trying fallback parsing method...");
            return parseFallbackSimple(json, centerLat, centerLon);
        }
        
        // Sort by distance
        stations.sort((a, b) -> Double.compare(a.getDistance(), b.getDistance()));
        
        return stations;
    }
    
    /**
     * Fallback parsing method - simpler approach that finds all lat/lon pairs.
     */
    private List<GasStation> parseFallbackSimple(String json, double centerLat, double centerLon) {
        List<GasStation> stations = new ArrayList<>();
        System.out.println("[MapService] Using fallback parser - searching for all lat/lon pairs");
        
        // Find all lat values and their positions
        Pattern latPattern = Pattern.compile("\"lat\"\\s*:\\s*([-\\d.]+)");
        Pattern lonPattern = Pattern.compile("\"lon\"\\s*:\\s*([-\\d.]+)");
        
        List<Double> lats = new ArrayList<>();
        List<Integer> latPositions = new ArrayList<>();
        Matcher latMatcher = latPattern.matcher(json);
        while (latMatcher.find()) {
            try {
                double lat = Double.parseDouble(latMatcher.group(1));
                lats.add(lat);
                latPositions.add(latMatcher.start());
            } catch (Exception e) {
                continue;
            }
        }
        
        List<Double> lons = new ArrayList<>();
        List<Integer> lonPositions = new ArrayList<>();
        Matcher lonMatcher = lonPattern.matcher(json);
        while (lonMatcher.find()) {
            try {
                double lon = Double.parseDouble(lonMatcher.group(1));
                lons.add(lon);
                lonPositions.add(lonMatcher.start());
            } catch (Exception e) {
                continue;
            }
        }
        
        System.out.println("[MapService] Fallback: Found " + lats.size() + " lat values and " + lons.size() + " lon values");
        
        // Match lat/lon pairs that are close together (within 200 chars)
        for (int i = 0; i < lats.size(); i++) {
            double lat = lats.get(i);
            int latPos = latPositions.get(i);
            
            // Find closest lon
            double closestLon = 0;
            int minDistance = Integer.MAX_VALUE;
            for (int j = 0; j < lons.size(); j++) {
                int dist = Math.abs(lonPositions.get(j) - latPos);
                if (dist < minDistance && dist < 200) {
                    minDistance = dist;
                    closestLon = lons.get(j);
                }
            }
            
            if (minDistance < 200) {
                // Extract name if available near this position
                String name = "Petrol Station";
                Pattern namePattern = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
                Matcher nameMatcher = namePattern.matcher(json);
                int closestNameDist = Integer.MAX_VALUE;
                
                while (nameMatcher.find()) {
                    int dist = Math.abs(nameMatcher.start() - latPos);
                    if (dist < closestNameDist && dist < 1000) {
                        closestNameDist = dist;
                        name = nameMatcher.group(1);
                    }
                }
                
                GasStation station = new GasStation(name, "", lat, closestLon);
                station.calculateDistance(centerLat, centerLon);
                stations.add(station);
            }
        }
        
        System.out.println("[MapService] Fallback parser found " + stations.size() + " stations");
        stations.sort((a, b) -> Double.compare(a.getDistance(), b.getDistance()));
        return stations;
    }
    
    /**
     * Alternative parsing method for responses that don't have the standard "elements" key.
     */
    private List<GasStation> parseDirectElements(String json, double centerLat, double centerLon) {
        return parseFallbackSimple(json, centerLat, centerLon);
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

    /**
     * Generates an HTML string with embedded OpenStreetMap iframe for display in JEditorPane.
     * Uses OpenStreetMap website embedding which complies with their usage policy.
     * 
     * @param lat Center latitude
     * @param lon Center longitude
     * @param stations List of stations to display
     * @param width Width of the map container in pixels
     * @param height Height of the map container in pixels
     * @return HTML string with embedded map iframe
     */
    public String generateMapHtml(double lat, double lon, List<GasStation> stations, int width, int height) {
        try {
            // Calculate appropriate zoom level based on number of stations
            int zoom = 14;
            if (stations != null && !stations.isEmpty()) {
                if (stations.size() > 10) {
                    zoom = 13;
                } else if (stations.size() > 5) {
                    zoom = 14;
                } else {
                    zoom = 15;
                }
            }

            // Build HTML with OpenStreetMap iframe embed (compliant with OSM usage policy)
            // Using OpenStreetMap's embed URL which doesn't violate tile usage policy
            StringBuilder html = new StringBuilder();
            html.append("<html><head><style>");
            html.append("body { margin: 0; padding: 10px; font-family: 'Segoe UI', sans-serif; background-color: #F5F5F5; }");
            html.append(".map-container { text-align: center; background-color: #FFFFFF; border: 1px solid #DDDDDD; border-radius: 4px; padding: 10px; }");
            html.append(".map-info { margin-top: 10px; color: #666666; font-size: 12px; }");
            html.append(".station-list { margin-top: 10px; text-align: left; font-size: 11px; color: #333333; }");
            html.append("iframe { border: 1px solid #CCCCCC; border-radius: 4px; }");
            html.append("</style></head><body>");
            
            html.append("<div class='map-container'>");
            
            // Calculate bounding box and URLs for map display
            double bboxSize = 0.01; // Approximate bbox size
            if (zoom <= 13) bboxSize = 0.02;
            else if (zoom >= 15) bboxSize = 0.005;
            
            String mapExternalUrl = String.format(
                "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f&zoom=%d",
                lat, lon, zoom
            );
            
            // Generate static map image URL
            String staticMapUrl = generateStaticMapImageUrl(lat, lon, stations, zoom);
            
            // Store coordinates for alternative URL method
            this.lat = lat;
            this.lon = lon;
            this.zoom = zoom;
            
            // Try to fetch and embed the map image as base64 data URI
            // This allows it to display directly in JEditorPane without external URL issues
            String mapImageDataUri = fetchMapImageAsDataUri(staticMapUrl);
            
            if (mapImageDataUri != null && !mapImageDataUri.isEmpty()) {
                // Successfully fetched map image - display it
                html.append("<div style='text-align: center; margin: 10px 0;'>");
                html.append("<img src='").append(mapImageDataUri).append("' ");
                html.append("alt='Map View' ");
                html.append("style='max-width: ").append(width - 60).append("px; max-height: ").append(height - 100).append("px; border: 1px solid #CCCCCC; border-radius: 4px; display: block; margin: 0 auto;' />");
                html.append("</div>");
            } else {
                // Fallback: Show styled representation with coordinates
                html.append("<div style='text-align: center; margin: 20px 0; padding: 40px; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); border-radius: 8px;'>");
                html.append("<div style='font-size: 48px; color: white; margin-bottom: 15px;'>[Map]</div>");
                html.append("<div style='font-size: 18px; color: white; font-weight: bold; margin-bottom: 10px;'>Location on Map</div>");
                html.append("<div style='font-size: 14px; color: rgba(255,255,255,0.9); margin-bottom: 15px;'>");
                html.append(String.format("Latitude: %.6f<br>Longitude: %.6f", lat, lon));
                html.append("</div>");
                if (stations != null && !stations.isEmpty()) {
                    html.append("<div style='font-size: 14px; color: rgba(255,255,255,0.9);'>");
                    html.append(stations.size()).append(" station(s) found nearby");
                    html.append("</div>");
                }
                html.append("</div>");
            }
            
            html.append("<div class='map-info'>");
            html.append("<strong>Location:</strong> ").append(String.format("%.4f, %.4f", lat, lon));
            if (stations != null && !stations.isEmpty()) {
                html.append(" | <strong>Stations Found:</strong> ").append(stations.size());
            }
            html.append(" | <a href='").append(mapExternalUrl);
            html.append("' target='_blank' style='color: #1CB5E0; text-decoration: none;'>Open in OpenStreetMap →</a>");
            html.append("</div>");
            
            // Add station markers information
            if (stations != null && !stations.isEmpty() && stations.size() <= 5) {
                html.append("<div class='station-list'>");
                html.append("<strong>Nearest Stations:</strong><br>");
                for (int i = 0; i < Math.min(stations.size(), 5); i++) {
                    GasStation station = stations.get(i);
                    String name = station.getName() != null ? station.getName() : "Unknown";
                    html.append(String.format("%d. %s (%.2f km)<br>", i + 1, name, station.getDistance()));
                }
                html.append("</div>");
            }
            
            html.append("</div>");
            html.append("</body></html>");
            
            return html.toString();
        } catch (Exception e) {
            // Return error HTML if map generation fails
            return generateErrorMapHtml("Unable to load map", width, height);
        }
    }

    /**
     * Generates a static map image URL using a service that allows embedding.
     * Uses OpenStreetMap static map maker service.
     * 
     * @param lat Center latitude
     * @param lon Center longitude
     * @param stations List of stations
     * @param zoom Zoom level
     * @return URL string for the map image
     */
    private String generateStaticMapImageUrl(double lat, double lon, List<GasStation> stations, int zoom) {
        // Use a simple static map service that allows embedding
        // Try using a service that generates static map images
        
        // Option 1: Use staticmapmaker.com (free, no API key)
        int mapWidth = 600;
        int mapHeight = 400;
        String staticMapUrl = String.format(
            "https://staticmapmaker.com/img/staticmap?center=%.6f,%.6f&zoom=%d&size=%dx%d&maptype=roadmap",
            lat, lon, zoom, mapWidth, mapHeight
        );
        
        // If staticmapmaker doesn't work, we'll use a data URI placeholder
        // The onerror handler in the HTML will catch failures
        return staticMapUrl;
    }

    /**
     * Fetches a map image from URL and converts it to base64 data URI.
     * This allows embedding the image directly in HTML without external URL dependencies.
     * 
     * @param imageUrl URL of the map image
     * @return Base64 data URI string, or null if fetch fails
     */
    private String fetchMapImageAsDataUri(String imageUrl) {
        try {
            System.out.println("[MapService] Attempting to fetch map image from: " + imageUrl);
            
            java.net.URL url = new java.net.URL(imageUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000); // Increased timeout
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            conn.setRequestProperty("Accept", "image/png,image/jpeg,image/*,*/*");
            
            int responseCode = conn.getResponseCode();
            System.out.println("[MapService] HTTP Response Code: " + responseCode);
            
            if (responseCode != HttpURLConnection.HTTP_OK) {
                System.out.println("[MapService] Failed to fetch map image: HTTP " + responseCode);
                // Try alternative URL
                return tryAlternativeMapUrl(imageUrl, this.lat, this.lon, this.zoom);
            }
            
            // Read image bytes
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream is = conn.getInputStream()) {
                byte[] buffer = new byte[8192]; // Larger buffer
                int bytesRead;
                int totalBytes = 0;
                while ((bytesRead = is.read(buffer)) != -1) {
                    baos.write(buffer, 0, bytesRead);
                    totalBytes += bytesRead;
                    // Limit to 2MB to avoid memory issues
                    if (totalBytes > 2 * 1024 * 1024) {
                        System.out.println("[MapService] Image too large, truncating");
                        break;
                    }
                }
            }
            
            byte[] imageBytes = baos.toByteArray();
            if (imageBytes.length == 0) {
                System.out.println("[MapService] Map image is empty");
                return tryAlternativeMapUrl(imageUrl, this.lat, this.lon, this.zoom);
            }
            
            // Convert to base64
            String base64Image = java.util.Base64.getEncoder().encodeToString(imageBytes);
            
            // Determine content type from URL or response
            String contentType = "image/png";
            String contentTypeHeader = conn.getContentType();
            if (contentTypeHeader != null && contentTypeHeader.startsWith("image/")) {
                contentType = contentTypeHeader;
            } else if (imageUrl.toLowerCase().contains(".jpg") || imageUrl.toLowerCase().contains(".jpeg")) {
                contentType = "image/jpeg";
            }
            
            String dataUri = "data:" + contentType + ";base64," + base64Image;
            System.out.println("[MapService] Successfully fetched and encoded map image (" + imageBytes.length + " bytes)");
            return dataUri;
            
        } catch (Exception e) {
            System.err.println("[MapService] Error fetching map image: " + e.getMessage());
            e.printStackTrace();
            // Try alternative URL
            return tryAlternativeMapUrl(imageUrl, this.lat, this.lon, this.zoom);
        }
    }
    
    /**
     * Tries alternative map URL if primary fails.
     */
    private String tryAlternativeMapUrl(String originalUrl, double lat, double lon, int zoom) {
        try {
            // Try using OpenStreetMap tile server directly
            double n = Math.pow(2, zoom);
            int xtile = (int) ((lon + 180) / 360 * n);
            int ytile = (int) ((1 - Math.log(Math.tan(Math.toRadians(lat)) + 
                    1 / Math.cos(Math.toRadians(lat))) / Math.PI) / 2 * n);
            
            String tileUrl = String.format("https://tile.openstreetmap.org/%d/%d/%d.png", zoom, xtile, ytile);
            System.out.println("[MapService] Trying alternative tile URL: " + tileUrl);
            
            // Only try if different URL to prevent infinite loop
            if (!tileUrl.equals(originalUrl)) {
                // Fetch the tile directly
                java.net.URL url = new java.net.URL(tileUrl);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
                
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    try (java.io.InputStream is = conn.getInputStream()) {
                        byte[] buffer = new byte[8192];
                        int bytesRead;
                        while ((bytesRead = is.read(buffer)) != -1) {
                            baos.write(buffer, 0, bytesRead);
                        }
                    }
                    byte[] imageBytes = baos.toByteArray();
                    if (imageBytes.length > 0) {
                        String base64Image = java.util.Base64.getEncoder().encodeToString(imageBytes);
                        System.out.println("[MapService] Alternative URL succeeded (" + imageBytes.length + " bytes)");
                        return "data:image/png;base64," + base64Image;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[MapService] Alternative URL also failed: " + e.getMessage());
        }
        return null;
    }
    
    /**
     * Generates an error HTML message when map cannot be loaded.
     * 
     * @param errorMessage Error message to display
     * @param width Width of the container
     * @param height Height of the container
     * @return HTML string with error message
     */
    public String generateErrorMapHtml(String errorMessage, int width, int height) {
        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>");
        html.append("body { margin: 0; padding: 10px; font-family: 'Segoe UI', sans-serif; background-color: #F5F5F5; }");
        html.append(".error-container { text-align: center; background-color: #FFFFFF; border: 1px solid #DDDDDD; border-radius: 4px; padding: 20px; }");
        html.append(".error-message { color: #666666; font-size: 14px; margin-top: 10px; }");
        html.append("</style></head><body>");
        html.append("<div class='error-container' style='width: ").append(width - 40).append("px; height: ").append(height - 40).append("px; display: flex; align-items: center; justify-content: center; flex-direction: column;'>");
        html.append("<div style='font-size: 48px; color: #999999;'>[Map]</div>");
        html.append("<div class='error-message'>").append(errorMessage).append("</div>");
        html.append("</div>");
        html.append("</body></html>");
        return html.toString();
    }
}

