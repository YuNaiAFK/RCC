package com.rcc.router;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.URI;
import org.json.JSONArray;
import org.json.JSONException;

final class AddressHistory {
    private static final int LIMIT = 10;
    private final SharedPreferences data;

    AddressHistory(Context context) {
        data = context.getSharedPreferences("router_history", Context.MODE_PRIVATE);
    }

    JSONArray entries() {
        try { return new JSONArray(data.getString("recent", "[]")); }
        catch (JSONException ignored) { return new JSONArray(); }
    }

    void record(URI address) {
        String recent = RouterAddress.origin(address);
        JSONArray old = entries();
        JSONArray next = new JSONArray().put(recent);
        for (int i = 0; i < old.length() && next.length() < LIMIT; i++) {
            String entry = old.optString(i);
            if (!entry.isEmpty() && !entry.equals(recent)) next.put(entry);
        }
        data.edit().putString("recent", next.toString()).apply();
    }

    String alias(String address) { return data.getString("alias:" + address, ""); }

    void setAlias(String address, String alias) {
        SharedPreferences.Editor edit = data.edit();
        if (alias.isEmpty()) edit.remove("alias:" + address);
        else edit.putString("alias:" + address, alias);
        edit.apply();
    }

    void remove(String address) {
        JSONArray old = entries();
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            String entry = old.optString(i);
            if (!entry.isEmpty() && !entry.equals(address)) next.put(entry);
        }
        data.edit().putString("recent", next.toString()).remove("alias:" + address).apply();
    }

    void clear() { data.edit().clear().apply(); }
}
