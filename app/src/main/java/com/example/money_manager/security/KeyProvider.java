package com.example.money_manager.security;

public interface KeyProvider {
    /**
     * Επιστρέφει το τρέχον active key ID (για versioned headers / rotation).
     */
    String getActiveKeyId();

    /**
     * Επιστρέφει το συμμετρικό κλειδί (π.χ. 32 bytes) για το local encrypted DB.
     */
    byte[] getOrCreateDatabaseKey();
}