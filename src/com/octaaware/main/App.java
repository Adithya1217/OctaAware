package com.octaaware.main;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Objects;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Ensure SQLite driver is loaded before any database operations
                ensureSqliteDriver();
                System.out.println("[App] SQLite driver loaded successfully");
            } catch (Exception e) {
                System.err.println("[App] Failed to load SQLite driver: " + e.getMessage());
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, 
                    "Failed to initialize database driver. Please ensure sqlite-jdbc-3.50.3.0.jar is in the lib folder.",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Database connection is now lazy-loaded when first needed
            // This allows the UI to start quickly and only connect when required
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }

    private static void ensureSqliteDriver() throws SQLException, IOException {
        try {
            Class.forName("org.sqlite.JDBC");
            return;
        } catch (ClassNotFoundException ignore) {
            // Attempt to load the driver from the local lib directory
        }

        Path jarPath = Paths.get("lib", "sqlite-jdbc-3.50.3.0.jar");
        if (!Files.exists(jarPath)) {
            throw new IOException("SQLite JDBC jar not found at " + jarPath.toAbsolutePath());
        }

        try {
            URL jarUrl = jarPath.toAbsolutePath().toUri().toURL();
            URLClassLoader loader = new URLClassLoader(new URL[]{jarUrl}, App.class.getClassLoader());
            Driver driver = (Driver) Class.forName("org.sqlite.JDBC", true, loader)
                    .getDeclaredConstructor()
                    .newInstance();
            DriverManager.registerDriver(new DriverShim(driver));
        } catch (SQLException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SQLException("Unable to load SQLite JDBC driver", ex);
        }
    }

    private static class DriverShim implements Driver {

        private final Driver delegate;

        private DriverShim(Driver delegate) {
            this.delegate = Objects.requireNonNull(delegate, "delegate");
        }

        @Override
        public boolean acceptsURL(String url) throws SQLException {
            return delegate.acceptsURL(url);
        }

        @Override
        public Connection connect(String url, java.util.Properties info) throws SQLException {
            return delegate.connect(url, info);
        }

        @Override
        public int getMajorVersion() {
            return delegate.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return delegate.getMinorVersion();
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, java.util.Properties info) throws SQLException {
            return delegate.getPropertyInfo(url, info);
        }

        @Override
        public boolean jdbcCompliant() {
            return delegate.jdbcCompliant();
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            return delegate.getParentLogger();
        }
    }
}
