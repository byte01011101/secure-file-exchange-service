package org.example.securefileexchangeservice.security;

public final class SecurityContext {

    private static final ThreadLocal<String> API_KEY = new ThreadLocal<>();

    public static void setApiKey(String apiKey) {
        API_KEY.set(apiKey);
    }

    public static String getApiKey() {
        return API_KEY.get();
    }

    public static void clear() {
        API_KEY.remove();
    }

    private SecurityContext() {}
}
