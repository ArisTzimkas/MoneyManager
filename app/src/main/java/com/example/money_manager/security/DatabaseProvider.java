package com.example.money_manager.security;

import android.content.Context;

import androidx.room.Room;

import com.example.money_manager.database.Migration1to2;
import com.example.money_manager.database.Migration2to3;
import com.example.money_manager.database.MyDatabase;

import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

public final class DatabaseProvider {

    private static final String DB_NAME = "UserDB";
    private static volatile MyDatabase instance;

    private DatabaseProvider() {
    }

    public static MyDatabase getDatabase(Context context) {
        return getDatabase(context, CryptoAlgorithm.SQLCIPHER_AES256);
    }

    public static MyDatabase getDatabase(Context context, CryptoAlgorithm requestedAlgorithm) {
        CryptoAlgorithm active = CryptoAlgorithm.requireAllowed(requestedAlgorithm.getId());

        if (instance == null) {
            synchronized (DatabaseProvider.class) {
                if (instance == null) {
                    Context appContext = context.getApplicationContext();
                    KeyProvider keyProvider = new AndroidKeystoreKeyProvider(appContext);
                    byte[] dbKey = keyProvider.getOrCreateDatabaseKey();

                    try {
                        SupportOpenHelperFactory factory = buildOpenHelperFactory(active, dbKey);
                        instance = Room.databaseBuilder(appContext, MyDatabase.class, DB_NAME)
                                .openHelperFactory(factory)
                                .addMigrations(new Migration1to2(1, 2), new Migration2to3(2, 3))
                                .allowMainThreadQueries()
                                .build();
                    } finally {
                        AndroidKeystoreKeyProvider.wipe(dbKey);
                    }
                }
            }
        }
        return instance;
    }

    private static SupportOpenHelperFactory buildOpenHelperFactory(
            CryptoAlgorithm algorithm,
            byte[] dbKey
    ) {
        if (algorithm == CryptoAlgorithm.SQLCIPHER_AES256) {
            System.loadLibrary("sqlcipher");
            return new SupportOpenHelperFactory(dbKey);
        }
        throw new SecurityException("Unsupported database algorithm: " + algorithm.getId());
    }
}