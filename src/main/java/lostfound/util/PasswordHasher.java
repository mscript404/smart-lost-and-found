package lostfound.util;

import org.mindrot.jbcrypt.BCrypt;

// Handles password hashing so we never store plain passwords.
public class PasswordHasher {

    // Turn a plain password into a safe hash.
    // 12 = how slow the hash is (higher = harder to crack, but slower). Number of hashing iterations = 2¹² = 4,096 rounds.
    // The salt is random and built into the result, so each hash is unique.
    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(12));
    }

    // Check a login attempt: does this plain password match the stored hash?
    // Returns true only if it matches. 
    public static boolean check(String plain, String hash) {
        return BCrypt.checkpw(plain, hash);
    }
}