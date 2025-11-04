package com.octaaware.model;

/**
 * Model class representing a petrol/gas station with location and distance information.
 */
public class GasStation {

    private String name;
    private String address;
    private double latitude;
    private double longitude;
    private double distance; // Distance in kilometers

    public GasStation() {
    }

    public GasStation(String name, String address, double latitude, double longitude) {
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distance = 0.0;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public double getDistance() {
        return distance;
    }

    public void setDistance(double distance) {
        this.distance = distance;
    }

    /**
     * Calculates the distance from a given point using the Haversine formula.
     * 
     * @param lat Latitude of the reference point
     * @param lon Longitude of the reference point
     */
    public void calculateDistance(double lat, double lon) {
        final int EARTH_RADIUS_KM = 6371;
        
        double lat1Rad = Math.toRadians(lat);
        double lat2Rad = Math.toRadians(this.latitude);
        double deltaLatRad = Math.toRadians(this.latitude - lat);
        double deltaLonRad = Math.toRadians(this.longitude - lon);
        
        double a = Math.sin(deltaLatRad / 2) * Math.sin(deltaLatRad / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(deltaLonRad / 2) * Math.sin(deltaLonRad / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        this.distance = EARTH_RADIUS_KM * c;
    }

    @Override
    public String toString() {
        return String.format("%s - %.2f km", name, distance);
    }
}

