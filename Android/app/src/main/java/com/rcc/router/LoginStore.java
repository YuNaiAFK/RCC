package com.rcc.router;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONArray;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class LoginStore {
    private static final String ALIAS = "rcc_login_v1";
    private final SharedPreferences data;

    LoginStore(Context context) {
        data = context.getSharedPreferences("router_logins", Context.MODE_PRIVATE);
    }

    boolean has(String origin) { return data.contains(origin); }
    void remove(String origin) { data.edit().remove(origin).apply(); }

    void save(String origin, String username, String password) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key(true));
        cipher.updateAAD(origin.getBytes(StandardCharsets.UTF_8));
        String json = new JSONArray().put(username).put(password).toString();
        byte[] encrypted = cipher.doFinal(json.getBytes(StandardCharsets.UTF_8));
        data.edit().putString(origin, encode(cipher.getIV()) + "." + encode(encrypted)).apply();
    }

    String[] read(String origin) throws Exception {
        String[] parts = data.getString(origin, "").split("\\.", -1);
        if (parts.length != 2) throw new IllegalStateException("Invalid login record");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(false),
                new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        cipher.updateAAD(origin.getBytes(StandardCharsets.UTF_8));
        byte[] clear = cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP));
        try {
            JSONArray json = new JSONArray(new String(clear, StandardCharsets.UTF_8));
            return new String[] { json.getString(0), json.getString(1) };
        } finally {
            java.util.Arrays.fill(clear, (byte) 0);
        }
    }

    private SecretKey key(boolean create) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        SecretKey key = (SecretKey) store.getKey(ALIAS, null);
        if (key != null) return key;
        if (!create) throw new IllegalStateException("Login key is unavailable");
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return generator.generateKey();
    }

    private String encode(byte[] bytes) { return Base64.encodeToString(bytes, Base64.NO_WRAP); }
}
