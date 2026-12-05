package com.rcc.router;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class UpdateFeed {
    private static final String ROOT = "https://github.com/YuNaiAFK/RCC/releases";
    private static final String API = "https://api.github.com/repos/YuNaiAFK/RCC/releases/latest";
    private static final String APK = "RCC-debug.apk";

    static String latest() throws IOException, JSONException {
        HttpURLConnection request = (HttpURLConnection) new URL(API).openConnection();
        request.setInstanceFollowRedirects(false);
        request.setConnectTimeout(6000);
        request.setReadTimeout(6000);
        request.setRequestProperty("Accept", "application/vnd.github+json");
        request.setRequestProperty("User-Agent", "RCC-Android");
        try {
            if (request.getResponseCode() != 200) throw new IOException("Release feed unavailable");
            try (InputStream in = request.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (out.size() + count > 262144) throw new IOException("Release feed too large");
                    out.write(buffer, 0, count);
                }
                JSONObject release = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
                String tag = release.getString("tag_name");
                if (!ReleaseVersion.newer(tag, "0.0") || release.optBoolean("draft") ||
                        release.optBoolean("prerelease")) throw new IOException("Invalid stable release");
                JSONArray assets = release.getJSONArray("assets");
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    if (APK.equals(asset.optString("name")) && "uploaded".equals(asset.optString("state"))
                            && (ROOT + "/download/" + tag + "/" + APK).equals(asset.optString("browser_download_url")))
                        return tag;
                }
                throw new IOException("No published Android APK");
            }
        } finally {
            request.disconnect();
        }
    }

    static String page(String tag) { return ROOT + "/tag/" + tag; }
}
