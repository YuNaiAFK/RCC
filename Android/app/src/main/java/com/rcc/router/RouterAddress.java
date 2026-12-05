package com.rcc.router;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RouterAddress {
    private static final Pattern ADDRESS = Pattern.compile(
        "(?:(https?)://)?(\\[[0-9a-f:.]+\\]|[0-9]{1,3}(?:\\.[0-9]{1,3}){3})(?::([0-9]{1,5}))?/?",
        Pattern.CASE_INSENSITIVE);

    static URI parse(String input) {
        Matcher match = ADDRESS.matcher(input.trim());
        if (!match.matches()) throw invalid();
        String host = match.group(2);
        if (!host.startsWith("[")) {
            for (String part : host.split("\\.")) {
                if (Integer.parseInt(part) > 255 || (part.length() > 1 && part.startsWith("0")))
                    throw invalid();
            }
        }
        int port = match.group(3) == null ? -1 : Integer.parseInt(match.group(3));
        if (port == 0 || port > 65535) throw invalid();
        String scheme = match.group(1) == null ? "http" : match.group(1).toLowerCase(Locale.ROOT);
        URI uri = URI.create(scheme + "://" + host + (port < 0 ? "" : ":" + port) + "/");
        if (uri.getHost() == null) throw invalid();
        return uri;
    }

    static String origin(URI uri) {
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (host == null || uri.getUserInfo() != null ||
                !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)))
            throw invalid();
        scheme = scheme.toLowerCase(Locale.ROOT);
        int port = uri.getPort();
        if (port == ("https".equals(scheme) ? 443 : 80)) port = -1;
        return scheme + "://" + host.toLowerCase(Locale.ROOT) + (port < 0 ? "" : ":" + port);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("无效的 IP 地址");
    }
}
