package com.octaaware.model;

public class User {

    private int id;
    private String fullName;
    private String username;
    private String password;
    private String vehicleMake;
    private String vehicleModel;
    private int vehicleYear;

    public User() {
    }

    public User(int id, String fullName, String username, String password,
                String vehicleMake, String vehicleModel, int vehicleYear) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.password = password;
        this.vehicleMake = vehicleMake;
        this.vehicleModel = vehicleModel;
        this.vehicleYear = vehicleYear;
    }

    public User(String fullName, String username, String password,
                String vehicleMake, String vehicleModel, int vehicleYear) {
        this(0, fullName, username, password, vehicleMake, vehicleModel, vehicleYear);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getVehicleMake() {
        return vehicleMake;
    }

    public void setVehicleMake(String vehicleMake) {
        this.vehicleMake = vehicleMake;
    }

    public String getVehicleModel() {
        return vehicleModel;
    }

    public void setVehicleModel(String vehicleModel) {
        this.vehicleModel = vehicleModel;
    }

    public int getVehicleYear() {
        return vehicleYear;
    }

    public void setVehicleYear(int vehicleYear) {
        this.vehicleYear = vehicleYear;
    }
}
