package com.octaaware.util;

/**
 * Utility class for input validation and sanitization.
 * Provides methods to validate usernames, passwords, and sanitize user inputs
 * to prevent SQL injection and script injection attacks.
 */
public class InputValidator {

    /**
     * Validates username according to requirements:
     * - Must be 4-20 characters long
     * - Contains only letters, numbers, or underscores
     * - Must start with a letter
     * 
     * @param username The username to validate
     * @return Validation result with error message if invalid, null if valid
     */
    public static String validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return "Username cannot be empty.";
        }
        
        username = username.trim();
        
        // Check length: 4-20 characters
        if (username.length() < 4) {
            return "Username must be at least 4 characters long.";
        }
        if (username.length() > 20) {
            return "Username must not exceed 20 characters.";
        }
        
        // Check if starts with a letter
        if (!Character.isLetter(username.charAt(0))) {
            return "Username must start with a letter.";
        }
        
        // Check if contains only letters, numbers, or underscores
        for (char c : username.toCharArray()) {
            if (!Character.isLetterOrDigit(c) && c != '_') {
                return "Username can only contain letters, numbers, and underscores.";
            }
        }
        
        return null; // Valid username
    }

    /**
     * Validates password according to strong password requirements:
     * - Minimum 8 characters
     * - At least one uppercase letter
     * - At least one lowercase letter
     * - At least one number
     * - At least one special character (!@#$%^&*()_+-=[]{}|;:,.<>?)
     * 
     * Special exception: If username is "admin" and password is "123", validation passes.
     * 
     * @param password The password to validate
     * @param username The username associated with the password (for admin exception)
     * @return Validation result with error message if invalid, null if valid
     */
    public static String validatePassword(String password, String username) {
        if (password == null || password.isEmpty()) {
            return "Password cannot be empty.";
        }
        
        // Special exception: admin user with password "123"
        if ("admin".equalsIgnoreCase(username) && "123".equals(password)) {
            return null; // Valid for admin
        }
        
        // Check minimum length: 8 characters
        if (password.length() < 8) {
            return "Password must be at least 8 characters long.";
        }
        
        boolean hasUpperCase = false;
        boolean hasLowerCase = false;
        boolean hasDigit = false;
        boolean hasSpecialChar = false;
        
        String specialChars = "!@#$%^&*()_+-=[]{}|;:,.<>?";
        
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpperCase = true;
            } else if (Character.isLowerCase(c)) {
                hasLowerCase = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (specialChars.indexOf(c) >= 0) {
                hasSpecialChar = true;
            }
        }
        
        // Build error message for missing requirements
        if (!hasUpperCase) {
            return "Password must contain at least one uppercase letter.";
        }
        if (!hasLowerCase) {
            return "Password must contain at least one lowercase letter.";
        }
        if (!hasDigit) {
            return "Password must contain at least one number.";
        }
        if (!hasSpecialChar) {
            return "Password must contain at least one special character (!@#$%^&*()_+-=[]{}|;:,.<>?).";
        }
        
        return null; // Valid password
    }
    
    /**
     * Validates password according to strong password requirements (legacy method for backward compatibility).
     * Uses default empty username, so admin exception won't apply.
     * 
     * @param password The password to validate
     * @return Validation result with error message if invalid, null if valid
     * @deprecated Use validatePassword(String password, String username) instead
     */
    @Deprecated
    public static String validatePassword(String password) {
        return validatePassword(password, "");
    }

    /**
     * Sanitizes input to prevent SQL injection and script injection.
     * Removes or escapes potentially dangerous characters while preserving
     * legitimate input for names and other text fields.
     * 
     * @param input The input string to sanitize
     * @return Sanitized string safe for database storage
     */
    public static String sanitizeInput(String input) {
        if (input == null) {
            return "";
        }
        
        // Trim whitespace
        String sanitized = input.trim();
        
        // Remove or escape SQL injection patterns
        // Replace single quotes with escaped version (though we use PreparedStatement, this adds extra safety)
        sanitized = sanitized.replace("'", "''");
        
        // Remove potentially dangerous script tags and patterns
        sanitized = sanitized.replaceAll("(?i)<script[^>]*>.*?</script>", "");
        sanitized = sanitized.replaceAll("(?i)<iframe[^>]*>.*?</iframe>", "");
        sanitized = sanitized.replaceAll("(?i)javascript:", "");
        sanitized = sanitized.replaceAll("(?i)on\\w+\\s*=", "");
        
        // Remove null bytes
        sanitized = sanitized.replace("\0", "");
        
        return sanitized;
    }

    /**
     * Sanitizes username input - more restrictive than general input.
     * Only allows alphanumeric characters and underscores.
     * 
     * @param input The username to sanitize
     * @return Sanitized username
     */
    public static String sanitizeUsername(String input) {
        if (input == null) {
            return "";
        }
        
        // Remove all non-alphanumeric characters except underscores
        return input.replaceAll("[^a-zA-Z0-9_]", "");
    }

    /**
     * Validates and sanitizes full name input.
     * Allows letters, spaces, hyphens, and apostrophes for names.
     * 
     * @param fullName The full name to validate
     * @return Validation result with error message if invalid, null if valid
     */
    public static String validateFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Full name cannot be empty.";
        }
        
        String trimmed = fullName.trim();
        
        // Check minimum length
        if (trimmed.length() < 2) {
            return "Full name must be at least 2 characters long.";
        }
        
        // Check if contains only letters, spaces, hyphens, and apostrophes
        for (char c : trimmed.toCharArray()) {
            if (!Character.isLetter(c) && c != ' ' && c != '-' && c != '\'') {
                return "Full name can only contain letters, spaces, hyphens, and apostrophes.";
            }
        }
        
        return null; // Valid full name
    }
}

