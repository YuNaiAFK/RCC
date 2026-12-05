package com.rcc.router;

final class RouterAddressTest {
    public static void main(String[] args) {
        check(" 192.168.1.1 ", "http://192.168.1.1/");
        check("HTTPS://192.168.0.1:8443/", "https://192.168.0.1:8443/");
        check("[fd00::1]:8080", "http://[fd00::1]:8080/");
        for (String input : new String[] {"", "256.0.0.1", "012.0.0.1", "127.1",
                 "192.168.1.1:0", "192.168.1.1:65536", "192.168.1.1@10.0.0.1",
                 "example.com", "file:///192.168.1.1", "[1234:::5]", "192.168.1.1/admin"}) {
            try {
                RouterAddress.parse(input);
                throw new AssertionError("Accepted invalid address: " + input);
            } catch (IllegalArgumentException expected) { }
        }
        if (!"https://192.168.1.1".equals(RouterAddress.origin(RouterAddress.parse("https://192.168.1.1:443"))))
            throw new AssertionError("Explicit default port should not create a separate origin");
        if (!"http://192.168.1.1:8080".equals(RouterAddress.origin(RouterAddress.parse("192.168.1.1:8080"))))
            throw new AssertionError("Non-default port must be part of the origin");
        if (!ReleaseVersion.newer("v1.10", "1.9") || !ReleaseVersion.newer("v1.5.1", "1.5")
                || ReleaseVersion.newer("v1.5.0", "1.5") || ReleaseVersion.newer("v1.4", "1.5")
                || ReleaseVersion.newer("v2.0-beta", "1.5") || ReleaseVersion.newer("v1.5/e", "1.4"))
            throw new AssertionError("Release version ordering");
        System.out.println("Router address tests passed.");
    }

    private static void check(String input, String expected) {
        String result = RouterAddress.parse(input).toString();
        if (!expected.equals(result)) throw new AssertionError(input + " -> " + result);
    }
}
