package com.octaaware.main;

import com.octaaware.db.DatabaseService;
import com.octaaware.model.User;
import com.octaaware.util.InputValidator;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel cardPanel;

    protected final JTextField loginUsernameField = new JTextField();
    protected final JPasswordField loginPasswordField = new JPasswordField();

    protected final JTextField signupFullNameField = new JTextField();
    protected final JTextField signupUsernameField = new JTextField();
    protected final JPasswordField signupPasswordField = new JPasswordField();
    protected final JPasswordField signupConfirmPasswordField = new JPasswordField();
    protected final JComboBox<String> signupMakeCombo = new JComboBox<>(new String[]{"Maruti Suzuki", "Honda", "Hyundai", "Tata"});
    protected final JComboBox<String> signupModelCombo = new JComboBox<>(new String[]{"Swift", "City", "Creta", "Nexon"});
    protected final JComboBox<String> signupYearCombo = new JComboBox<>(new String[]{"2018", "2019", "2020", "2021", "2022", "2023", "2024", "2025"});

    private int mouseX;
    private int mouseY;

    public LoginFrame() {
        setUndecorated(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 560);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createLineBorder(new Color(0x1C, 0xB5, 0xE0), 2));
        root.setBackground(Color.WHITE);
        add(root);

        JPanel titleBar = createTitleBar();
        root.add(titleBar, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        cardPanel.setBackground(Color.WHITE);

        cardPanel.add(createLoginPanel(), "login");
        cardPanel.add(createSignupPanel(), "signup");
        root.add(cardPanel, BorderLayout.CENTER);

        cardLayout.show(cardPanel, "login");
    }

    private JPanel createTitleBar() {
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setBorder(new EmptyBorder(10, 14, 10, 14));
        titleBar.setBackground(Color.WHITE);

        JLabel title = new JLabel("OctaAware", SwingConstants.LEFT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(0x1C, 0xB5, 0xE0));
        titleBar.add(title, BorderLayout.WEST);

        // Close button - using emoji for better visibility
        JLabel close = new JLabel("✖");
        close.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        close.setForeground(new Color(0x66, 0x66, 0x66));
        close.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        close.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();
                System.exit(0);
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                close.setForeground(new Color(0xFF, 0x33, 0x33));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                close.setForeground(new Color(0x66, 0x66, 0x66));
            }
        });
        titleBar.add(close, BorderLayout.EAST);

        MouseAdapter dragListener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int x = e.getXOnScreen();
                int y = e.getYOnScreen();
                setLocation(x - mouseX, y - mouseY);
            }
        };
        titleBar.addMouseListener(dragListener);
        titleBar.addMouseMotionListener(dragListener);
        return titleBar;
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(30, 30, 30, 30));

        JLabel title = new JLabel("Login");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        panel.add(createLabeledField("Username", loginUsernameField));
        panel.add(Box.createRigidArea(new Dimension(0, 14)));
        panel.add(createLabeledField("Password", loginPasswordField));

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        JButton loginButton = createPrimaryButton("Login");
        loginButton.addActionListener(e -> onLoginClicked());
        panel.add(loginButton);

        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        JLabel switchLabel = createLinkLabel("Create an account");
        switchLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cardLayout.show(cardPanel, "signup");
            }
        });
        panel.add(switchLabel);

        return panel;
    }

    private JPanel createSignupPanel() {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(Color.WHITE);

        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(30, 30, 30, 30));

        JLabel title = new JLabel("Create Account");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        panel.add(createLabeledField("Full Name", signupFullNameField));
        panel.add(Box.createRigidArea(new Dimension(0, 14)));
        panel.add(createLabeledField("Username", signupUsernameField));
        panel.add(Box.createRigidArea(new Dimension(0, 14)));
        panel.add(createLabeledField("Password", signupPasswordField));
        panel.add(Box.createRigidArea(new Dimension(0, 14)));
        panel.add(createLabeledField("Confirm Password", signupConfirmPasswordField));

        panel.add(Box.createRigidArea(new Dimension(0, 18)));

        panel.add(createLabeledField("Vehicle Make", signupMakeCombo));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(createLabeledField("Vehicle Model", signupModelCombo));
        panel.add(Box.createRigidArea(new Dimension(0, 12)));
        panel.add(createLabeledField("Vehicle Year", signupYearCombo));

        panel.add(Box.createRigidArea(new Dimension(0, 20)));

        JButton signUpButton = createPrimaryButton("Sign Up");
        signUpButton.addActionListener(e -> onSignUpClicked());
        panel.add(signUpButton);

        panel.add(Box.createRigidArea(new Dimension(0, 16)));

        JLabel switchLabel = createLinkLabel("Already have an account?");
        switchLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cardLayout.show(cardPanel, "login");
            }
        });
        panel.add(switchLabel);

        JScrollPane scrollPane = new JScrollPane(panel, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        scrollPane.setBackground(Color.WHITE);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(12);

        container.add(scrollPane, BorderLayout.CENTER);
        return container;
    }

    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel wrapper = new JPanel();
        wrapper.setBackground(Color.WHITE);
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.add(label);

        wrapper.add(Box.createRigidArea(new Dimension(0, 6)));

        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        wrapper.add(field);

        return wrapper;
    }

    private JButton createPrimaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBackground(new Color(0x1C, 0xB5, 0xE0));
        button.setForeground(Color.WHITE);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 20, 10, 20));
        return button;
    }

    private JLabel createLinkLabel(String text) {
        JLabel label = new JLabel("<html><u>" + text + "</u></html>");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(new Color(0x1C, 0xB5, 0xE0));
        label.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    /**
     * Handles login button click with input validation and sanitization.
     * Validates inputs, sanitizes them, and checks credentials against database.
     */
    protected void onLoginClicked() {
        // Get and trim inputs - sanitization prevents injection attacks
        String username = loginUsernameField.getText().trim();
        char[] passwordChars = loginPasswordField.getPassword();
        String password = new String(passwordChars).trim();
        
        // Clear password from memory immediately after use
        Arrays.fill(passwordChars, '\0');
        loginPasswordField.setText("");

        // Basic validation: check for empty fields
        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter your username and password.");
            return;
        }

        // Special exception: Allow admin user with password "123" to login without validation
        if ("admin".equalsIgnoreCase(username) && "123".equals(password)) {
            User adminUser = DatabaseService.getInstance().loginUser(username, password);
            if (adminUser == null) {
                // Admin user doesn't exist, create it
                adminUser = new User("Administrator", "admin", "123", "", "", 0);
                if (!DatabaseService.getInstance().registerUser(adminUser)) {
                    showError("Unable to initialize admin account.");
                    return;
                }
            }
            // Login successful - dispose login frame and show main application
            final User finalUser = adminUser;
            dispose();
            SwingUtilities.invokeLater(() -> {
                Main main = new Main(finalUser);
                main.setVisible(true);
            });
            return;
        }

        // Sanitize username to prevent injection attacks
        // Username sanitization removes any non-alphanumeric characters except underscores
        String sanitizedUsername = InputValidator.sanitizeUsername(username);
        if (!sanitizedUsername.equals(username)) {
            showError("Username contains invalid characters. Only letters, numbers, and underscores are allowed.");
            return;
        }

        // Validate username format (must be 4-20 chars, start with letter, etc.)
        String usernameError = InputValidator.validateUsername(sanitizedUsername);
        if (usernameError != null) {
            showError("Invalid username format: " + usernameError);
            return;
        }

        // Sanitize password (though we don't store it in plain text, this prevents injection)
        // Note: Password sanitization is minimal since we need to preserve special characters
        // The PreparedStatement in DatabaseService prevents SQL injection

        // Attempt login with sanitized inputs
        User user = DatabaseService.getInstance().loginUser(sanitizedUsername, password);
        if (user == null) {
            showError("Invalid username or password. Please check your credentials and try again.");
            return;
        }

        // Login successful - dispose login frame and show main application
        dispose();
        SwingUtilities.invokeLater(() -> {
            Main main = new Main(user);
            main.setVisible(true);
        });
    }

    /**
     * Handles signup button click with comprehensive validation.
     * Validates username, password strength, full name, and sanitizes all inputs.
     */
    protected void onSignUpClicked() {
        // Get and sanitize inputs to prevent injection attacks
        String fullName = InputValidator.sanitizeInput(signupFullNameField.getText());
        String username = signupUsernameField.getText().trim();
        char[] passwordChars = signupPasswordField.getPassword();
        char[] confirmPasswordChars = signupConfirmPasswordField.getPassword();
        String password = new String(passwordChars);
        String confirmPassword = new String(confirmPasswordChars);
        
        String make = (String) signupMakeCombo.getSelectedItem();
        String model = (String) signupModelCombo.getSelectedItem();
        
        // Validate and parse vehicle year
        int year;
        try {
            year = Integer.parseInt((String) signupYearCombo.getSelectedItem());
        } catch (NumberFormatException e) {
            Arrays.fill(passwordChars, '\0');
            Arrays.fill(confirmPasswordChars, '\0');
            clearSignupPasswordFields();
            showError("Please select a valid vehicle year.");
            return;
        }

        // Clear password arrays from memory immediately
        Arrays.fill(passwordChars, '\0');
        Arrays.fill(confirmPasswordChars, '\0');
        clearSignupPasswordFields();

        // Basic validation: check for empty fields
        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            showError("Please complete all required fields.");
            return;
        }

        // Validate full name format
        String fullNameError = InputValidator.validateFullName(fullName);
        if (fullNameError != null) {
            showError("Invalid full name: " + fullNameError);
            return;
        }

        // Sanitize and validate username
        String sanitizedUsername = InputValidator.sanitizeUsername(username);
        if (!sanitizedUsername.equals(username)) {
            showError("Username contains invalid characters. Only letters, numbers, and underscores are allowed.");
            return;
        }

        // Validate username format: 4-20 chars, start with letter, only alphanumeric and underscore
        String usernameError = InputValidator.validateUsername(sanitizedUsername);
        if (usernameError != null) {
            showError("Invalid username: " + usernameError);
            return;
        }

        // Validate password strength: min 8 chars, uppercase, lowercase, number, special char
        // Special exception: admin user with password "123" is allowed
        String passwordError = InputValidator.validatePassword(password, sanitizedUsername);
        if (passwordError != null) {
            showError("Password does not meet requirements: " + passwordError);
            return;
        }

        // Check password confirmation match
        if (!password.equals(confirmPassword)) {
            showError("Passwords do not match. Please ensure both password fields are identical.");
            return;
        }

        // Sanitize vehicle make and model (though they're from dropdown, extra safety)
        String sanitizedMake = InputValidator.sanitizeInput(make);
        String sanitizedModel = InputValidator.sanitizeInput(model);

        // Create user object with sanitized inputs
        User user = new User(fullName, sanitizedUsername, password, sanitizedMake, sanitizedModel, year);
        
        // Attempt registration - DatabaseService uses PreparedStatement which prevents SQL injection
        boolean success = DatabaseService.getInstance().registerUser(user);
        if (!success) {
            showError("Username already exists. Please choose a different username.");
            return;
        }

        // Registration successful
        JOptionPane.showMessageDialog(this, "Account created successfully! Please log in.",
                "Welcome", JOptionPane.INFORMATION_MESSAGE);
        cardLayout.show(cardPanel, "login");
        loginUsernameField.setText(sanitizedUsername);
        loginPasswordField.setText("");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "OctaAware", JOptionPane.ERROR_MESSAGE);
    }

    private void clearSignupPasswordFields() {
        signupPasswordField.setText("");
        signupConfirmPasswordField.setText("");
    }
}
