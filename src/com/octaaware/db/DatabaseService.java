package com.octaaware.db;

import com.octaaware.model.FuelLog;
import com.octaaware.model.User;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseService {

    // Store database in db folder within project directory
    private static final String DB_FOLDER_NAME = "db";
    private static final String DB_FILE_NAME = "octaaware.db";
    private static String DB_URL;
    private static DatabaseService instance;
    private Connection connection;
    // Simple in-memory user store used when DB is not initialized.
    private final Map<String, User> inMemoryUsers = new HashMap<>();

    static {
        // Initialize database path to db folder in project directory
        // Get the project directory (where the application is run from)
        String projectDir = System.getProperty("user.dir");
        File dbFolder = new File(projectDir, DB_FOLDER_NAME);
        File dbFile = new File(dbFolder, DB_FILE_NAME);
        String dbPath = dbFile.getAbsolutePath();
        DB_URL = "jdbc:sqlite:" + dbPath.replace("\\", "/");
        System.out.println("[Database] Database will be stored at: " + dbPath);
    }

    private DatabaseService() {
    }

    public static synchronized DatabaseService getInstance() {
        if (instance == null) {
            instance = new DatabaseService();
        }
        return instance;
    }

    public void initDatabase() throws SQLException {
        if (connection != null && isValidConnection()) {
            return;
        }
        
        // Ensure SQLite driver is loaded
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found. Please ensure sqlite-jdbc-3.50.3.0.jar is in the classpath.", e);
        }
        
        ensureDatabaseFile();
        System.out.println("[Database] Connecting to database at: " + DB_URL);
        connection = DriverManager.getConnection(DB_URL);
        System.out.println("[Database] Connection established successfully");
        
        // Set auto-commit to false for manual transaction control
        // This ensures proper commit/rollback handling for data integrity
        connection.setAutoCommit(false);
        createTables();
        seedVehicleCompatibility();
        seedFuelLogs();
        System.out.println("[Database] Database initialization completed");
    }

    /**
     * Validates that the database connection is still open and valid.
     * This prevents using a stale or closed connection.
     */
    private boolean isValidConnection() {
        if (connection == null) {
            return false;
        }
        try {
            // Check if connection is valid by attempting a simple query
            return !connection.isClosed() && connection.isValid(1);
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Initializes the database connection if it hasn't been initialized yet.
     * Validates existing connections before creating a new one.
     */
    private synchronized void initializeIfNeeded() {
        if (connection != null && isValidConnection()) {
            return;
        }
        // If connection exists but is invalid, close it
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                // Ignore close errors
            }
            connection = null;
        }
        try {
            initDatabase();
        } catch (SQLException e) {
            System.err.println("[OctaAware] Failed to initialize database: " + e.getMessage());
            // Connection remains null, will use in-memory store
        }
    }

    /**
     * Ensures the database file exists at the determined path.
     * Creates the db folder if it doesn't exist, then creates the database file.
     */
    private void ensureDatabaseFile() {
        String projectDir = System.getProperty("user.dir");
        File dbFolder = new File(projectDir, DB_FOLDER_NAME);
        File dbFile = new File(dbFolder, DB_FILE_NAME);
        
        try {
            // Create db folder if it doesn't exist
            if (!dbFolder.exists()) {
                boolean created = dbFolder.mkdirs();
                if (!created) {
                    throw new IllegalStateException("Unable to create db folder at: " + dbFolder.getAbsolutePath());
                }
                System.out.println("[Database] Created db folder: " + dbFolder.getAbsolutePath());
            }
            
            // Create database file if it doesn't exist
            if (!dbFile.exists()) {
                boolean created = dbFile.createNewFile();
                if (!created) {
                    throw new IllegalStateException("Unable to create database file at: " + dbFile.getAbsolutePath());
                }
                System.out.println("[Database] Created database file: " + dbFile.getAbsolutePath());
            } else {
                System.out.println("[Database] Using existing database file: " + dbFile.getAbsolutePath());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create database file at: " + dbFile.getAbsolutePath(), e);
        }
    }

    private void createTables() throws SQLException {
        String createFuelLogs = "CREATE TABLE IF NOT EXISTS fuel_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "date TEXT NOT NULL,"
                + "odometer INTEGER NOT NULL,"
                + "liters REAL NOT NULL,"
                + "cost REAL NOT NULL,"
                + "location TEXT"
                + ")";

        String createVehicleCompatibility = "CREATE TABLE IF NOT EXISTS vehicle_compatibility ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "make TEXT NOT NULL,"
                + "model TEXT NOT NULL,"
                + "year INTEGER NOT NULL,"
                + "status TEXT NOT NULL"
                + ")";

        String createUsers = "CREATE TABLE IF NOT EXISTS users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "full_name TEXT NOT NULL,"
                + "username TEXT NOT NULL UNIQUE,"
                + "password TEXT NOT NULL,"
                + "vehicle_make TEXT,"
                + "vehicle_model TEXT,"
                + "vehicle_year INTEGER"
                + ")";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createFuelLogs);
            stmt.execute(createVehicleCompatibility);
            stmt.execute(createUsers);
            connection.commit();
            System.out.println("[Database] Commit successful: createTables");
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        }
    }

    private void seedVehicleCompatibility() throws SQLException {
        String checkExisting = "SELECT COUNT(*) FROM vehicle_compatibility";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(checkExisting)) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insert = "INSERT INTO vehicle_compatibility (make, model, year, status) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(insert)) {
                    addVehicleBatch(ps, "Maruti Suzuki", "Swift", 2023, "E20 Compatible");
                    addVehicleBatch(ps, "Honda", "City", 2020, "E10 Compatible");
                    addVehicleBatch(ps, "Hyundai", "Creta", 2022, "E20 Compatible");
                }
                connection.commit();
                System.out.println("[Database] Commit successful: seedVehicleCompatibility");
            }
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        }
    }

    private void seedFuelLogs() throws SQLException {
        String checkExisting = "SELECT COUNT(*) FROM fuel_logs";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(checkExisting)) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insert = "INSERT INTO fuel_logs (date, odometer, liters, cost, location) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(insert)) {
                    addFuelLogBatch(ps, LocalDate.of(2025, 9, 18), 12500, 36.0, 3050.0, "Shell Koramangala");
                    addFuelLogBatch(ps, LocalDate.of(2025, 9, 25), 12950, 40.0, 3460.0, "IOCL Indiranagar");
                    addFuelLogBatch(ps, LocalDate.of(2025, 10, 2), 13420, 38.0, 3210.0, "BPCL Whitefield");
                    addFuelLogBatch(ps, LocalDate.of(2025, 10, 9), 13830, 42.0, 3640.0, "HPCL MG Road");
                }
                connection.commit();
                System.out.println("[Database] Commit successful: seedFuelLogs");
            }
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        }
    }

    private void addVehicleBatch(PreparedStatement ps, String make, String model, int year, String status) throws SQLException {
        ps.setString(1, make);
        ps.setString(2, model);
        ps.setInt(3, year);
        ps.setString(4, status);
        ps.addBatch();
        ps.executeBatch();
    }

    private void addFuelLogBatch(PreparedStatement ps, LocalDate date, int odometer, double liters, double cost, String location) throws SQLException {
        ps.setString(1, date.toString());
        ps.setInt(2, odometer);
        ps.setDouble(3, liters);
        ps.setDouble(4, cost);
        ps.setString(5, location);
        ps.addBatch();
        ps.executeBatch();
    }

    /**
     * Adds a fuel log entry to the database.
     * Uses explicit commit to ensure the data is immediately persisted to disk.
     */
    public void addFuelLog(FuelLog log) throws SQLException {
        initializeIfNeeded();
        if (connection == null) {
            throw new SQLException("Database connection not available");
        }
        String sql = "INSERT INTO fuel_logs (date, odometer, liters, cost, location) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, log.getDate().toString());
            ps.setInt(2, log.getOdometer());
            ps.setDouble(3, log.getLiters());
            ps.setDouble(4, log.getCost());
            ps.setString(5, log.getLocation());
            ps.executeUpdate();
            connection.commit();
            System.out.println("[Database] Commit successful: addFuelLog");
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        }
    }

    public List<FuelLog> getRecentFuelLogs() throws SQLException {
        initializeIfNeeded();
        // If DB not initialized, return sample data for demo
        if (connection == null) {
            List<FuelLog> sampleLogs = new ArrayList<>();
            
            // Add sample fuel logs
            addSampleLog(sampleLogs, LocalDate.of(2025, 10, 20), 14500, 42.0, 3450.0, "Shell Koramangala");
            addSampleLog(sampleLogs, LocalDate.of(2025, 10, 13), 14100, 38.5, 3200.0, "IOCL Indiranagar");
            addSampleLog(sampleLogs, LocalDate.of(2025, 10, 6), 13650, 40.0, 3350.0, "BPCL Whitefield");
            
            // Calculate mileage for sample data
            calculateMileage(sampleLogs);
            return sampleLogs;
        }

        String sql = "SELECT id, date, odometer, liters, cost, location FROM fuel_logs ORDER BY date DESC LIMIT 15";
        List<FuelLog> logs = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                FuelLog log = new FuelLog();
                log.setId(rs.getInt("id"));
                log.setDate(LocalDate.parse(rs.getString("date")));
                log.setOdometer(rs.getInt("odometer"));
                log.setLiters(rs.getDouble("liters"));
                log.setCost(rs.getDouble("cost"));
                log.setLocation(rs.getString("location"));
                logs.add(log);
            }
        }
        Collections.reverse(logs);
        calculateMileage(logs);
        Collections.reverse(logs);
        return logs;
    }

    private void calculateMileage(List<FuelLog> logs) {
        for (int i = 1; i < logs.size(); i++) {
            FuelLog previous = logs.get(i - 1);
            FuelLog current = logs.get(i);
            int distance = current.getOdometer() - previous.getOdometer();
            if (distance > 0 && previous.getLiters() > 0) {
                double kmpl = distance / previous.getLiters();
                previous.setKmpl(roundTwoDecimals(kmpl));
            } else {
                previous.setKmpl(0);
            }
        }
        if (!logs.isEmpty()) {
            logs.get(logs.size() - 1).setKmpl(0);
        }
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void addSampleLog(List<FuelLog> logs, LocalDate date, int odometer, double liters, double cost, String location) {
        FuelLog log = new FuelLog();
        log.setId(logs.size() + 1);
        log.setDate(date);
        log.setOdometer(odometer);
        log.setLiters(liters);
        log.setCost(cost);
        log.setLocation(location);
        logs.add(log);
    }

    public String checkVehicleCompatibility(String make, String model, int year) throws SQLException {
        initializeIfNeeded();
        if (connection == null) {
            // Return sample compatibility status for demo
            if ("Maruti Suzuki".equals(make) && "Swift".equals(model)) {
                return "E20 Compatible";
            } else if ("Honda".equals(make) && "City".equals(model)) {
                return "E10 Compatible";
            } else if ("Hyundai".equals(make) && "Creta".equals(model)) {
                return "E20 Compatible";
            }
            return "E10 Compatible";
        }

        String sql = "SELECT status FROM vehicle_compatibility WHERE make = ? AND model = ? AND year = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, make);
            ps.setString(2, model);
            ps.setInt(3, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("status");
                }
            }
        }
        return "E10 Compatible";
    }

    public Map<String, String> getDashboardSummary() throws SQLException {
        Map<String, String> summary = new HashMap<>();
        initializeIfNeeded();
        if (connection == null) {
            // Return sample dashboard data for demo
            summary.put("averageMileage", "18.5");
            summary.put("lastTripCost", formatCurrency(3450));
            summary.put("compatibility", checkVehicleCompatibility("Maruti Suzuki", "Swift", 2023));
            return summary;
        }

        summary.put("averageMileage", calculateAverageMileage());
        summary.put("lastTripCost", getLastTripCost());
        summary.put("compatibility", checkVehicleCompatibility("Maruti Suzuki", "Swift", 2023));
        return summary;
    }

    private String calculateAverageMileage() throws SQLException {
        if (connection == null) {
            return "0";
        }

        String sql = "SELECT odometer, liters FROM fuel_logs ORDER BY date";
        List<Integer> odometers = new ArrayList<>();
        List<Double> liters = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                odometers.add(rs.getInt("odometer"));
                liters.add(rs.getDouble("liters"));
            }
        }

        if (odometers.size() < 2) {
            return "0";
        }

        double totalDistance = 0;
        double totalLiters = 0;
        for (int i = 1; i < odometers.size(); i++) {
            int distance = odometers.get(i) - odometers.get(i - 1);
            double fuelUsed = liters.get(i - 1);
            if (distance > 0 && fuelUsed > 0) {
                totalDistance += distance;
                totalLiters += fuelUsed;
            }
        }

        if (totalLiters == 0) {
            return "0";
        }
        double avg = totalDistance / totalLiters;
        return String.format("%.2f", avg);
    }

    private String getLastTripCost() throws SQLException {
        String sql = "SELECT cost FROM fuel_logs ORDER BY date DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return formatCurrency(rs.getDouble("cost"));
            }
        }
        return formatCurrency(0);
    }

    private String formatCurrency(double amount) {
        if (amount <= 0) {
            return "\u20B9 0";
        }
        return String.format("\u20B9 %,.0f", amount);
    }

    /**
     * Registers a new user in the database.
     * Uses explicit commit to ensure the user data is immediately persisted.
     */
    public boolean registerUser(User user) {
        initializeIfNeeded();
        // If DB not initialized, use in-memory store for quick local testing.
        if (connection == null) {
            synchronized (inMemoryUsers) {
                if (inMemoryUsers.containsKey(user.getUsername())) {
                    return false;
                }
                // assign a fake id
                user.setId(inMemoryUsers.size() + 1);
                inMemoryUsers.put(user.getUsername(), user);
                return true;
            }
        }

        String sql = "INSERT INTO users (full_name, username, password, vehicle_make, vehicle_model, vehicle_year) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getVehicleMake());
            ps.setString(5, user.getVehicleModel());
            if (user.getVehicleYear() == 0) {
                ps.setNull(6, java.sql.Types.INTEGER);
            } else {
                ps.setInt(6, user.getVehicleYear());
            }
            ps.executeUpdate();
            connection.commit();
            System.out.println("[Database] Commit successful: registerUser");
            return true;
        } catch (SQLException ex) {
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                System.err.println("[Database] Rollback failed: " + rollbackEx.getMessage());
            }
            return false;
        }
    }

    public User loginUser(String username, String password) {
        initializeIfNeeded();
        // If DB not initialized, check in-memory store
        if (connection == null) {
            synchronized (inMemoryUsers) {
                User u = inMemoryUsers.get(username);
                if (u != null && u.getPassword().equals(password)) {
                    return u;
                }
                return null;
            }
        }

        String sql = "SELECT id, full_name, username, password, vehicle_make, vehicle_model, vehicle_year "
                + "FROM users WHERE username = ? AND password = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setFullName(rs.getString("full_name"));
                    user.setUsername(rs.getString("username"));
                    user.setPassword(rs.getString("password"));
                    user.setVehicleMake(rs.getString("vehicle_make"));
                    user.setVehicleModel(rs.getString("vehicle_model"));
                    user.setVehicleYear(rs.getInt("vehicle_year"));
                    return user;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public Connection getConnection() {
        return connection;
    }
}
