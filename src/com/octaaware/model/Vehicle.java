package com.octaaware.model;

public class Vehicle {

    private String make;
    private String model;
    private int year;
    private String compatibility;

    public Vehicle() {
    }

    public Vehicle(String make, String model, int year, String compatibility) {
        this.make = make;
        this.model = model;
        this.year = year;
        this.compatibility = compatibility;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getCompatibility() {
        return compatibility;
    }

    public void setCompatibility(String compatibility) {
        this.compatibility = compatibility;
    }
}
