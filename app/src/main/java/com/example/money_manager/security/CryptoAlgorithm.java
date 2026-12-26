package com.example.money_manager.security;

public enum CryptoAlgorithm {
    // Local at-rest encryption (quantum-resistant symmetric)
    SQLCIPHER_AES256("sqlcipher-aes256", 1, false),

    // Local tamper-evident audit log (Post-Quantum Digital Signature)
    ML_DSA_65("ml-dsa-65", 1, false),

    // Παράδειγμα deprecated αλγορίθμου για demo downgrade-guard στη συνέντευξη
    LEGACY_PLAINTEXT("plaintext", 0, true);

    private final String id;
    private final int schemaVersion;
    private final boolean deprecated;

    CryptoAlgorithm(String id, int schemaVersion, boolean deprecated) {
        this.id = id;
        this.schemaVersion = schemaVersion;
        this.deprecated = deprecated;
    }

    public String getId() {
        return id;
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public boolean isDeprecated() {
        return deprecated;
    }

    public static CryptoAlgorithm requireAllowed(String id) {
        for (CryptoAlgorithm alg : values()) {
            if (alg.id.equals(id)) {
                if (alg.deprecated) {
                    throw new SecurityException("Downgrade blocked: Algorithm " + id + " is deprecated.");
                }
                return alg;
            }
        }
        throw new SecurityException("Unknown or unsupported algorithm: " + id);
    }
}