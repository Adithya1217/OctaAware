package com.octaaware.model;

import java.time.LocalDate;

public class FuelLog {

    private int id;
    private LocalDate date;
    private int odometer;
    private double liters;
    private double cost;
    private String location;
    private double kmpl;

    public FuelLog() {
    }

    public FuelLog(int id, LocalDate date, int odometer, double liters, double cost, String location) {
        this.id = id;
        this.date = date;
        this.odometer = odometer;
        this.liters = liters;
        this.cost = cost;
        this.location = location;
        this.kmpl = 0d;
    }

    public FuelLog(LocalDate date, int odometer, double liters, double cost, String location) {
        this(0, date, odometer, liters, cost, location);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getOdometer() {
        return odometer;
    }

    public void setOdometer(int odometer) {
        this.odometer = odometer;
    }

    public double getLiters() {
        return liters;
    }

    public void setLiters(double liters) {
        this.liters = liters;
    }

    public double getCost() {
        return cost;
    }

    public void setCost(double cost) {
        this.cost = cost;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getKmpl() {
        return kmpl;
    }

    public void setKmpl(double kmpl) {
        this.kmpl = kmpl;
    }
}
