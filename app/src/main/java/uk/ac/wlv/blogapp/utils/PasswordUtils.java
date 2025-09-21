package uk.ac.wlv.blogapp.utils;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtils {
    // Hash password using BCrypt with a specified log_rounds (work factor)
    public static String hashPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(12)); // 12 is a reasonable work factor
    }

    // Verify password against stored hash
    public static boolean checkPassword(String password, String hashed) {
        try {
            return BCrypt.checkpw(password, hashed);
        } catch (Exception e) {
            return false; // Handle invalid hash gracefully
        }
    }
}