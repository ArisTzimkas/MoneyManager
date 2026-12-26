package com.example.money_manager.security;

public interface AuditSigner {
    CryptoAlgorithm getAlgorithm();

    String getKeyId();

    byte[] sign(byte[] data);

    boolean verify(byte[] data, byte[] signature);
}