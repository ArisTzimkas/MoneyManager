package com.example.money_manager.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class AndroidKeystoreKeyProvider implements KeyProvider {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String WRAP_KEY_ALIAS = "money_manager_db_wrap_key_v1";
    private static final String PREFS_NAME = "money_manager_crypto_meta";
    private static final String KEY_ID_PREF = "active_db_key_id";
    private static final String WRAPPED_DEK_PREF = "wrapped_db_dek";
    private static final String IV_PREF = "wrapped_db_dek_iv";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    private final Context appContext;
    private final SharedPreferences prefs;

    public AndroidKeystoreKeyProvider(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public String getActiveKeyId() {
        String existing = prefs.getString(KEY_ID_PREF, null);
        if (existing != null) {
            return existing;
        }
        String newId = "db-key-" + UUID.randomUUID();
        prefs.edit().putString(KEY_ID_PREF, newId).apply();
        return newId;
    }

    @Override
    public byte[] getOrCreateDatabaseKey() {
        String keyId = getActiveKeyId();
        String wrappedB64 = prefs.getString(WRAPPED_DEK_PREF, null);
        String ivB64 = prefs.getString(IV_PREF, null);

        try {
            SecretKey wrapKey = getOrCreateWrapKey();

            if (wrappedB64 != null && ivB64 != null) {
                byte[] wrapped = Base64.decode(wrappedB64, Base64.NO_WRAP);
                byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);

                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
                cipher.init(Cipher.DECRYPT_MODE, wrapKey, spec);
                cipher.updateAAD(keyId.getBytes(StandardCharsets.UTF_8));
                return cipher.doFinal(wrapped);
            }

            byte[] rawDek = new byte[32];
            new SecureRandom().nextBytes(rawDek);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, wrapKey);
            cipher.updateAAD(keyId.getBytes(StandardCharsets.UTF_8));
            byte[] wrapped = cipher.doFinal(rawDek);
            byte[] iv = cipher.getIV();

            prefs.edit()
                    .putString(WRAPPED_DEK_PREF, Base64.encodeToString(wrapped, Base64.NO_WRAP))
                    .putString(IV_PREF, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .apply();

            return rawDek;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load or provision database key", e);
        }
    }

    private SecretKey getOrCreateWrapKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);

        KeyStore.Entry entry = keyStore.getEntry(WRAP_KEY_ALIAS, null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                WRAP_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        keyGenerator.init(spec);
        return keyGenerator.generateKey();
    }

    public static void wipe(byte[] key) {
        if (key != null) {
            Arrays.fill(key, (byte) 0);
        }
    }
}