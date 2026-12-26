package com.hananiafood.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utilitas hashing dan verifikasi password menggunakan jBCrypt.
 */
public final class PasswordUtil {

    private static final int BCRYPT_COST = 10;

    private PasswordUtil() {
    }

    public static String hashPassword(String plain) {
        if (plain == null || plain.isEmpty()) {
            throw new IllegalArgumentException("Password tidak boleh kosong.");
        }
        return BCrypt.hashpw(plain, BCrypt.gensalt(BCRYPT_COST));
    }

    public static boolean verifyPassword(String plain, String hash) {
        if (plain == null || hash == null || hash.isBlank()) {
            return false;
        }
        String normalized = hash.trim();
        if (normalized.startsWith("$2y$") || normalized.startsWith("$2b$")) {
            normalized = "$2a$" + normalized.substring(4);
        }
        try {
            return BCrypt.checkpw(plain, normalized);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
