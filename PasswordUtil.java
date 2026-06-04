import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    // Hash a plain password — call this when registering
    public static String hash(String plainPassword) {
        // gensalt(12) means 2^12 rounds — very secure
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    // Check plain password against hashed — call this when logging in
    public static boolean verify(String plainPassword, String hashedPassword) {
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    // Check if a string is already hashed (starts with $2a$)
    public static boolean isHashed(String password) {
        return password != null && password.startsWith("$2a$");
    }
}