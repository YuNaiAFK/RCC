package com.rcc.router;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ReleaseVersion {
    private static final Pattern VERSION = Pattern.compile("v?(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})(?:\\.(0|[1-9][0-9]{0,8}))?");

    static boolean newer(String latest, String current) {
        Matcher a = VERSION.matcher(latest);
        Matcher b = VERSION.matcher(current);
        if (!a.matches() || !b.matches()) return false;
        for (int i = 1; i <= 3; i++) {
            int left = a.group(i) == null ? 0 : Integer.parseInt(a.group(i));
            int right = b.group(i) == null ? 0 : Integer.parseInt(b.group(i));
            if (left != right) return left > right;
        }
        return false;
    }
}
